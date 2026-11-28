package pl.flighttracker.prices;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Szybki test z IntelliJ. Ustaw zmienna srodowiskowa SERPAPI_KEY w konfiguracji uruchomienia
 * (Run -> Edit Configurations -> Environment variables). Kazde uruchomienie zuzywa 1 wyszukiwanie.
 * Argumenty opcjonalne: ORIGIN DESTINATION DATA, np. WAW ALC 2027-06-20
 */
public class LocalCheck {

    public static void main(String[] args) throws Exception {
        String key = System.getenv("SERPAPI_KEY");
        if (key == null || key.isBlank()) {
            System.err.println("Ustaw zmienna srodowiskowa SERPAPI_KEY");
            return;
        }
        PriceQuery query = new PriceQuery(
                args.length > 0 ? args[0] : "WAW",
                args.length > 1 ? args[1] : "ALC",
                LocalDate.parse(args.length > 2 ? args[2] : "2027-06-20"),
                1, "PLN");
        Optional<PriceQuote> quote = new SerpApiPriceProvider(key).cheapest(query);
        System.out.println(quote.map(Object::toString).orElse("Brak lotow w tym dniu"));
    }
}
