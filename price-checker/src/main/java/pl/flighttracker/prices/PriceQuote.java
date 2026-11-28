package pl.flighttracker.prices;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Najtansza znaleziona oferta dla jednej daty wylotu. */
public record PriceQuote(String origin, String destination, LocalDate departureDate,
                        BigDecimal price, String currency, String airline, int stops,
                        int durationMinutes, String departureAirport,
                        String departureTime, Instant checkedAt) {
}
