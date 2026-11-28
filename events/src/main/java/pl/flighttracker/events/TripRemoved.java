package pl.flighttracker.events;

import java.time.Instant;

/** Trips publikuje, gdy przestaniesz sledzic trase. */
public record TripRemoved(String tripId, Instant occurredAt) {
    public static final String DETAIL_TYPE = "TripRemoved";
}
