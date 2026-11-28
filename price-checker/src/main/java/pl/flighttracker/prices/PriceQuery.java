package pl.flighttracker.prices;

import java.time.LocalDate;

/** Pytanie o najtanszy lot w jedna strone na konkretna date, np. WAW -> ALC 2027-06-20, 1 dorosly. */
public record PriceQuery(String origin, String destination, LocalDate departureDate, int adults, String currency) {
}
