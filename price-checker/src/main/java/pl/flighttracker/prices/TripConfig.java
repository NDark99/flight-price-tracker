package pl.flighttracker.prices;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Sledzona trasa. Etap 3: z zmiennych srodowiskowych Lambdy; od etapu 6 przyjdzie z serwisu Trips przez zdarzenia.
 */
public record TripConfig(String origin, String destination, LocalDate departureFrom, LocalDate departureTo,
                         int adults, String currency, int maxSearchesPerRun) {

    public static TripConfig fromEnv(Map<String, String> env) {
        return new TripConfig(
                required(env, "ORIGIN"),
                required(env, "DESTINATION"),
                LocalDate.parse(required(env, "DEPARTURE_FROM")),
                LocalDate.parse(required(env, "DEPARTURE_TO")),
                Integer.parseInt(env.getOrDefault("ADULTS", "1")),
                env.getOrDefault("CURRENCY", "PLN"),
                Integer.parseInt(env.getOrDefault("MAX_SEARCHES_PER_RUN", "11")));
    }

    /** Daty wylotu do sprawdzenia, ograniczone limitem wyszukiwan na jedno uruchomienie (ochrona limitu SerpApi). */
    public List<PriceQuery> queries() {
        List<PriceQuery> result = new ArrayList<>();
        for (LocalDate d = departureFrom; !d.isAfter(departureTo) && result.size() < maxSearchesPerRun; d = d.plusDays(1)) {
            result.add(new PriceQuery(origin, destination, d, adults, currency));
        }
        return result;
    }

    private static String required(Map<String, String> env, String name) {
        String value = env.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Brak zmiennej srodowiskowej " + name);
        }
        return value;
    }
}
