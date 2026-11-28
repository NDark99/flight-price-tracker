package pl.flighttracker.prices;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;

/** Najtansza znaleziona oferta dla jednej daty wylotu. */
public record PriceQuote(String origin, String destination, LocalDate departureDate,
                        BigDecimal price, String currency, String airline, int stops,
                        int durationMinutes, String departureAirport,
                        String departureTime, Instant checkedAt) {

    /** Cena na osobe: Google Flights podaje cene laczna za wszystkich pasazerow. Zaokraglona do pelnych zlotych. */
    public BigDecimal pricePerPerson(int people) {
        return price.divide(BigDecimal.valueOf(Math.max(1, people)), 0, RoundingMode.HALF_UP);
    }
}
