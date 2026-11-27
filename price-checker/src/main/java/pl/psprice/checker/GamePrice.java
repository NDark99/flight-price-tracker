package pl.psprice.checker;

import java.math.BigDecimal;
import java.time.Instant;

/** Cena jednej gry w chwili sprawdzenia. */
public record GamePrice(String productId, String name, BigDecimal price, String currency, Instant checkedAt) {
}
