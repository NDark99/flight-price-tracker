package pl.psprice.events;

import java.time.Instant;

/** Watchlist publikuje, gdy usuniesz gre z obserwowanych. */
public record GameRemoved(String productId, Instant occurredAt) {
    public static final String DETAIL_TYPE = "GameRemoved";
}
