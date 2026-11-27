package pl.flighttracker.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Trips publikuje, gdy dodasz trase do sledzenia, np. WAW -> ALC, wylot 20-30.06.2027. */
public record TripAdded(String tripId, String origin, String destination,
                        LocalDate departureFrom, LocalDate departureTo,
                        int adults, BigDecimal alertBelow, Instant occurredAt) {
    public static final String DETAIL_TYPE = "TripAdded";
}
