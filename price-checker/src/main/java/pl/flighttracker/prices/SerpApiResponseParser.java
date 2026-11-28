package pl.flighttracker.prices;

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

    public static Optional<PriceQuote> cheapest(String json, PriceQuery query, Instant checkedAt) throws PriceFetchException {
        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (Exception e) {
            throw new PriceFetchException("Niepoprawny JSON z SerpApi", e);
        }
        if (root.hasNonNull("error")) {
            String error = root.get("error").asText();
            String lower = error.toLowerCase();
            if (lower.contains("no results") || lower.contains("returned any results")) {
                return Optional.empty();
            }
            throw new PriceFetchException("SerpApi: " + error);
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

    private static PriceQuote toQuote(JsonNode offer, PriceQuery query, Instant checkedAt) {
        JsonNode legs = offer.path("flights");
        String airline = legs.isArray() && !legs.isEmpty() ? legs.get(0).path("airline").asText("") : "";
        int stops = legs.isArray() ? Math.max(0, legs.size() - 1) : 0;
        JsonNode departure = legs.isArray() && !legs.isEmpty() ? legs.get(0).path("departure_airport") : null;
        String departureAirport = departure != null ? departure.path("id").asText("") : "";
        String departureTime = departure != null ? departure.path("time").asText("") : "";
        return new PriceQuote(query.origin(), query.destination(), query.departureDate(),
                new BigDecimal(offer.get("price").asText()), query.currency(), airline, stops,
                offer.path("total_duration").asInt(0), departureAirport, departureTime, checkedAt);
    }
}
