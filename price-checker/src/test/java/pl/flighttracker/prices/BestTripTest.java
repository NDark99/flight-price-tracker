package pl.flighttracker.prices;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.flighttracker.prices.PriceChangeTest.record;

class BestTripTest {

    @Test
    void picksCheapestPairWithinStayLength() {
        List<PriceRecord> prices = List.of(
                record("WAW", "ALC", "2027-06-15", 419),
                record("WAW", "ALC", "2027-06-16", 329),
                record("WAW", "ALC", "2027-06-20", 300),   // tanio, ale powrot 27-29.06 jest drogi
                record("ALC", "WAW", "2027-06-23", 358),
                record("ALC", "WAW", "2027-06-24", 313),
                record("ALC", "WAW", "2027-06-28", 470),
                record("ALC", "WAW", "2027-06-30", 403));

        BestTrip best = BestTrip.find(prices, "WAW", "ALC", 7, 9).orElseThrow();

        assertEquals(LocalDate.parse("2027-06-16"), best.outbound().departureDate());
        assertEquals(LocalDate.parse("2027-06-24"), best.inbound().departureDate());
        assertEquals(8, best.days());
        assertEquals(642, best.totalPerPerson().intValue());
    }

    @Test
    void noPairWhenStayDoesNotFit() {
        List<PriceRecord> prices = List.of(
                record("WAW", "ALC", "2027-06-15", 300),
                record("ALC", "WAW", "2027-06-18", 300));

        assertTrue(BestTrip.find(prices, "WAW", "ALC", 7, 9).isEmpty());
    }
}
