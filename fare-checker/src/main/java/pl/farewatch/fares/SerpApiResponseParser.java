package pl.farewatch.fares;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Czyta odpowiedz SerpApi (engine=google_flights). Oferty sa w tablicach "best_flights" i "other_flights";
 * kazda ma "price" (calkowita cena) i "flights" (odcinki lotu, wiecej niz jeden = przesiadka).
 */
public final class SerpApiResponseParser {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private SerpApiResponseParser() {
    }

    public static Optional<FareQuote> cheapest(String json, FareQuery query, Instant checkedAt) throws FareFetchException {
        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (Exception e) {
            throw new FareFetchException("Niepoprawny JSON z SerpApi", e);
        }
        if (root.hasNonNull("error")) {
            String error = root.get("error").asText();
            String lower = error.toLowerCase();
            if (lower.contains("no results") || lower.contains("returned any results")) {
                return Optional.empty();
            }
            throw new FareFetchException("SerpApi: " + error);
        }

        return Stream.concat(offers(root, "best_flights"), offers(root, "other_flights"))
                .filter(offer -> offer.hasNonNull("price"))
                .min((a, b) -> a.get("price").decimalValue().compareTo(b.get("price").decimalValue()))
                .map(offer -> toQuote(offer, query, checkedAt));
    }

    private static Stream<JsonNode> offers(JsonNode root, String field) {
        JsonNode array = root.path(field);
        return array.isArray() ? StreamSupport.stream(array.spliterator(), false) : Stream.empty();
    }

    private static FareQuote toQuote(JsonNode offer, FareQuery query, Instant checkedAt) {
        JsonNode legs = offer.path("flights");
        String airline = legs.isArray() && !legs.isEmpty() ? legs.get(0).path("airline").asText("") : "";
        int stops = legs.isArray() ? Math.max(0, legs.size() - 1) : 0;
        return new FareQuote(query.origin(), query.destination(), query.departureDate(),
                new BigDecimal(offer.get("price").asText()), query.currency(), airline, stops,
                offer.path("total_duration").asInt(0), checkedAt);
    }
}
