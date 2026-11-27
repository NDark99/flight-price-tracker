package pl.psprice.events;

import java.math.BigDecimal;
import java.time.Instant;

/** Watchlist publikuje, gdy dodasz gre do obserwowanych. */
public record GameAdded(String productId, String region, BigDecimal targetPrice, Instant occurredAt) {
    public static final String DETAIL_TYPE = "GameAdded";
}
