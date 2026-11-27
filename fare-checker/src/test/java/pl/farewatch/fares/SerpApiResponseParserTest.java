package pl.farewatch.fares;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SerpApiResponseParserTest {

    private static final Instant NOW = Instant.parse("2026-11-27T10:00:00Z");
    private static final FareQuery QUERY = new FareQuery("WAW", "ALC", LocalDate.parse("2027-06-20"), 1, "PLN");

    @Test
    void picksCheapestOfferAcrossBestAndOtherFlights() throws Exception {
        FareQuote q = SerpApiResponseParser.cheapest(fixture("serpapi-waw-alc.json"), QUERY, NOW).orElseThrow();

        assertEquals(0, new BigDecimal("512").compareTo(q.price()));
        assertEquals("Przykladowa Linia B", q.airline());
        assertEquals(1, q.stops());
        assertEquals(365, q.durationMinutes());
        assertEquals(LocalDate.parse("2027-06-20"), q.departureDate());
        assertEquals("PLN", q.currency());
    }

    @Test
    void returnsEmptyWhenNoFlightsThatDay() throws Exception {
        Optional<FareQuote> q = SerpApiResponseParser.cheapest(fixture("serpapi-no-results.json"), QUERY, NOW);
        assertTrue(q.isEmpty());
    }

    @Test
    void failsOnApiError() {
        assertThrows(FareFetchException.class,
                () -> SerpApiResponseParser.cheapest(fixture("serpapi-invalid-key.json"), QUERY, NOW));
    }

    private static String fixture(String name) throws IOException {
        try (InputStream in = SerpApiResponseParserTest.class.getResourceAsStream("/fixtures/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
