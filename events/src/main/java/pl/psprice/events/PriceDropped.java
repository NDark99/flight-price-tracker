package pl.psprice.events;

import java.math.BigDecimal;
import java.time.Instant;

/** Price Checker publikuje, gdy cena spadla wzgledem poprzedniego sprawdzenia albo osiagnela prog. */
public record PriceDropped(String productId, String name, BigDecimal oldPrice, BigDecimal newPrice,
                           String currency, String productUrl, Instant checkedAt) {
    public static final String DETAIL_TYPE = "PriceDropped";
}
