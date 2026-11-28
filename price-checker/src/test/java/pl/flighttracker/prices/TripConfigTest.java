package pl.flighttracker.prices;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TripConfigTest {

    private static final Map<String, String> ENV = Map.of(
            "ROUTES", "WAW-ALC:2027-06-20:2027-06-30; ALC-WAW:2027-06-27:2027-06-29",
            "ADULTS", "4");

    @Test
    void oneQueryPerDayForEachRoute() {
        List<PriceQuery> queries = TripConfig.fromEnv(ENV).queries();

        assertEquals(14, queries.size());
        assertEquals("WAW", queries.get(0).origin());
        assertEquals(LocalDate.parse("2027-06-20"), queries.get(0).departureDate());
        assertEquals(LocalDate.parse("2027-06-30"), queries.get(10).departureDate());
        assertEquals("ALC", queries.get(11).origin());
        assertEquals("WAW", queries.get(11).destination());
        assertEquals(LocalDate.parse("2027-06-29"), queries.get(13).departureDate());
        assertEquals(4, queries.get(0).adults());
        assertEquals("PLN", queries.get(0).currency());
    }

    @Test
    void respectsSearchLimitPerRun() {
        Map<String, String> env = new HashMap<>(ENV);
        env.put("MAX_SEARCHES_PER_RUN", "4");

        assertEquals(4, TripConfig.fromEnv(env).queries().size());
    }

    @Test
    void rejectsMalformedRoute() {
        assertThrows(IllegalStateException.class,
                () -> TripConfig.fromEnv(Map.of("ROUTES", "WAW-ALC:2027-06-20")));
    }
}
