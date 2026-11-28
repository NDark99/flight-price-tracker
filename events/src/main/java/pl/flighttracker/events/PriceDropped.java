package pl.flighttracker.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Price Checker publikuje, gdy najnizsza cena lotu na dana date spadla w porownaniu z poprzednim sprawdzeniem.
 * Ceny sa na osobe (tak je czyta czlowiek); {@code people} mowi, dla ilu osob szukano.
 */
public record PriceDropped(String route, String origin, String destination, LocalDate departureDate,
                           int people, BigDecimal oldPricePerPerson, BigDecimal newPricePerPerson,
                           String currency, String airline, int stops, String departs, Instant checkedAt) {
    public static final String DETAIL_TYPE = "PriceDropped";
    public static final String SOURCE = "pl.flighttracker.price-checker";
}
