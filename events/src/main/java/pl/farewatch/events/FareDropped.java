package pl.farewatch.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Fare Checker publikuje, gdy najnizsza cena lotu na dana date spadla albo zeszla ponizej progu alertu. */
public record FareDropped(String tripId, String origin, String destination, LocalDate departureDate,
                          BigDecimal oldPrice, BigDecimal newPrice, String currency,
                          String airline, int stops, Instant checkedAt) {
    public static final String DETAIL_TYPE = "FareDropped";
}
