package pl.farewatch.fares;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Najtansza znaleziona oferta dla jednej daty wylotu. */
public record FareQuote(String origin, String destination, LocalDate departureDate,
                        BigDecimal price, String currency, String airline, int stops,
                        int durationMinutes, Instant checkedAt) {
}
