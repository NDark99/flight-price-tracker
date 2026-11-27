package pl.psprice.checker;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JsonLdPriceParserTest {

    private static final Instant NOW = Instant.parse("2026-11-27T10:00:00Z");

    @Test
    void readsRegularPrice() throws Exception {
        GamePrice p = JsonLdPriceParser.parse(fixture("well-dweller.html"), "UP5155-PPSA38720_00-WELLDWELLER00000", NOW);

        assertEquals("Well Dweller", p.name());
        assertEquals(0, new BigDecimal("89").compareTo(p.price()));
        assertEquals("PLN", p.currency());
        assertEquals(NOW, p.checkedAt());
    }

    @Test
    void readsDiscountedPriceWithDecimals() throws Exception {
        GamePrice p = JsonLdPriceParser.parse(fixture("avatar-dlc-promo.html"), "EP0001-PPSA01575_00-AVATAR2DLC300000", NOW);

        assertEquals(0, new BigDecimal("68.40").compareTo(p.price()));
        assertEquals("EP0001-PPSA01575_00-AVATAR2DLC300000", p.productId());
    }

    @Test
    void failsClearlyWhenPageHasNoJsonLd() {
        assertThrows(PriceFetchException.class,
                () -> JsonLdPriceParser.parse(fixture("no-jsonld.html"), "X", NOW));
    }

    private static String fixture(String name) throws IOException {
        try (InputStream in = JsonLdPriceParserTest.class.getResourceAsStream("/fixtures/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
