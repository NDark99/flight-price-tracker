package pl.flighttracker.prices;

import org.junit.jupiter.api.Test;
import pl.flighttracker.events.BestTripFound;
import pl.flighttracker.events.PriceDropped;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CheckPricesHandlerTest {

    /** Historia w pamieci zamiast DynamoDB. */
    static class InMemoryHistory implements PriceHistory {
        final Map<String, PriceRecord> latest = new HashMap<>();
        final List<PriceRecord> saved = new ArrayList<>();

        @Override
        public Optional<PriceRecord> latest(String route, LocalDate date) {
            return Optional.ofNullable(latest.get(route + "#" + date));
        }

        @Override
        public void save(PriceRecord r) {
            saved.add(r);
            latest.put(r.route() + "#" + r.departureDate(), r);
        }
    }

    private static TripConfig trip() {
        return TripConfig.fromEnv(Map.of(
                "ROUTES", "WAW-ALC:2027-06-16:2027-06-16;ALC-WAW:2027-06-24:2027-06-24", "ADULTS", "4"));
    }

    /** Zrodlo cen: stala cena laczna za 4 osoby dla kazdej trasy. */
    private static FlightPriceProvider fixedPrices(int outTotal, int backTotal) {
        return query -> Optional.of(new PriceQuote(query.origin(), query.destination(), query.departureDate(),
                BigDecimal.valueOf(query.origin().equals("WAW") ? outTotal : backTotal), "PLN", "Wizz Air", 0, 220,
                query.origin(), query.departureDate() + " 07:05", Instant.parse("2026-11-28T08:00:00Z")));
    }

    @Test
    void savesEveryPriceAndPublishesOnlyWhenCheaper() {
        InMemoryHistory history = new InMemoryHistory();
        List<PriceDropped> published = new ArrayList<>();
        List<BestTripFound> bestTrips = new ArrayList<>();
        EventPublisher publisher = (type, detail) -> {
            if (detail instanceof PriceDropped d) {
                published.add(d);
            } else if (detail instanceof BestTripFound b) {
                bestTrips.add(b);
            }
        };
        List<String> logs = new ArrayList<>();

        String first = new CheckPricesHandler(trip(), () -> fixedPrices(1316, 1253), history, publisher, 7, 9)
                .run(logs::add);
        assertEquals("found=2 empty=0 failed=0 dropped=0", first);
        assertEquals(2, history.saved.size());
        assertTrue(published.isEmpty());
        assertEquals(1, bestTrips.size());
        assertEquals(0, BigDecimal.valueOf(642).compareTo(bestTrips.get(0).totalPerPerson()));
        assertEquals(8, bestTrips.get(0).days());

        // drugie sprawdzenie: wylot tanieje (1316 -> 1196 za 4 osoby, czyli 329 -> 299 na osobe), powrot bez zmian
        String second = new CheckPricesHandler(trip(), () -> fixedPrices(1196, 1253), history, publisher, 7, 9)
                .run(logs::add);
        assertEquals("found=2 empty=0 failed=0 dropped=1", second);
        assertEquals(4, history.saved.size());
        assertEquals(1, published.size());
        assertEquals(2, bestTrips.size());
        assertEquals(0, BigDecimal.valueOf(612).compareTo(bestTrips.get(1).totalPerPerson()));
        assertEquals("WAW-ALC", published.get(0).route());
        assertEquals(0, BigDecimal.valueOf(299).compareTo(published.get(0).newPricePerPerson()));
    }

    @Test
    void failureOfOneDateDoesNotStopTheRest() {
        InMemoryHistory history = new InMemoryHistory();
        FlightPriceProvider flaky = query -> {
            if (query.origin().equals("WAW")) {
                throw new PriceFetchException("SerpApi: timeout");
            }
            return fixedPrices(0, 1253).cheapest(query);
        };

        String result = new CheckPricesHandler(trip(), () -> flaky, history, (t, e) -> { }, 7, 9).run(l -> { });

        assertEquals("found=1 empty=0 failed=1 dropped=0", result);
        assertEquals(1, history.saved.size());
    }
}
