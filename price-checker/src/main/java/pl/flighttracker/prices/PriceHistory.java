package pl.flighttracker.prices;

import java.time.LocalDate;
import java.util.Optional;

/** Historia cen Price Checkera (wlasna baza serwisu). */
public interface PriceHistory {

    /** Ostatnio zapisana cena dla trasy i daty, jesli juz ja sprawdzalismy. */
    Optional<PriceRecord> latest(String route, LocalDate departureDate);

    void save(PriceRecord record);
}
