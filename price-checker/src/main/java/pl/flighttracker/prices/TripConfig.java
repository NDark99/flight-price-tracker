package pl.flighttracker.prices;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Sledzone trasy (np. wylot WAW-ALC i powrot ALC-WAW). Etap 3: ze zmiennych srodowiskowych Lambdy;
 * od etapu 6 trasy przyjda z serwisu Trips przez zdarzenia.
 *
 * <p>Zmienna ROUTES: trasy oddzielone srednikiem, kazda w formacie {@code SKAD-DOKAD:od:do},
 * np. {@code WAW-ALC:2027-06-20:2027-06-30;ALC-WAW:2027-06-27:2027-07-07}.
 */
public record TripConfig(List<Route> routes, int adults, String currency, int maxSearchesPerRun) {

    /** Jedna trasa w jedna strone i okno dat wylotu. */
    public record Route(String origin, String destination, LocalDate from, LocalDate to) {

        static Route parse(String text) {
            String[] parts = text.trim().split(":");
            String[] airports = parts.length == 3 ? parts[0].split("-") : new String[0];
            if (airports.length != 2) {
                throw new IllegalStateException("Zly format trasy '" + text + "', oczekiwano SKAD-DOKAD:od:do");
            }
            return new Route(airports[0].trim(), airports[1].trim(), LocalDate.parse(parts[1]), LocalDate.parse(parts[2]));
        }
    }

    public static TripConfig fromEnv(Map<String, String> env) {
        List<Route> routes = new ArrayList<>();
        for (String part : required(env, "ROUTES").split(";")) {
            if (!part.isBlank()) {
                routes.add(Route.parse(part));
            }
        }
        return new TripConfig(
                List.copyOf(routes),
                Integer.parseInt(env.getOrDefault("ADULTS", "1")),
                env.getOrDefault("CURRENCY", "PLN"),
                Integer.parseInt(env.getOrDefault("MAX_SEARCHES_PER_RUN", "20")));
    }

    /** Jedno wyszukiwanie na kazdy dzien kazdej trasy, ograniczone limitem na uruchomienie (ochrona limitu SerpApi). */
    public List<PriceQuery> queries() {
        List<PriceQuery> result = new ArrayList<>();
        for (Route route : routes) {
            for (LocalDate d = route.from(); !d.isAfter(route.to()) && result.size() < maxSearchesPerRun; d = d.plusDays(1)) {
                result.add(new PriceQuery(route.origin(), route.destination(), d, adults, currency));
            }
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
