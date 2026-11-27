package pl.flighttracker.prices;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TripConfigTest {

    private static final Map<String, String> ENV = Map.of(
            "ORIGIN", "WAW", "DESTINATION", "ALC",
            "DEPARTURE_FROM", "2027-06-20", "DEPARTURE_TO", "2027-06-30");

    @Test
    void oneQueryPerDayInWindow() {
        List<PriceQuery> queries = TripConfig.fromEnv(ENV).queries();

        assertEquals(11, queries.size());
        assertEquals(LocalDate.parse("2027-06-20"), queries.get(0).departureDate());
        assertEquals(LocalDate.parse("2027-06-30"), queries.get(10).departureDate());
        assertEquals(1, queries.get(0).adults());
        assertEquals("PLN", queries.get(0).currency());
    }

    @Test
    void respectsSearchLimitPerRun() {
        Map<String, String> env = new java.util.HashMap<>(ENV);
        env.put("MAX_SEARCHES_PER_RUN", "4");

        assertEquals(4, TripConfig.fromEnv(env).queries().size());
    }
}
