package pl.psprice.checker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wyciaga cene ze strony produktu PS Store.
 * Strona zawiera blok JSON-LD (standard schema.org/Product), ktory czytaja wyszukiwarki:
 * {"@type":"Product","name":"...","sku":"...","offers":{"price":89,"priceCurrency":"PLN"}}
 * To aktualna cena, czyli po ewentualnej promocji.
 */
public final class JsonLdPriceParser {

    private static final Pattern JSON_LD = Pattern.compile(
            "<script[^>]*id=\"mfe-jsonld-tags\"[^>]*>(.*?)</script>", Pattern.DOTALL);

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonLdPriceParser() {
    }

    public static GamePrice parse(String html, String productId, Instant checkedAt) throws PriceFetchException {
        Matcher matcher = JSON_LD.matcher(html);
        if (!matcher.find()) {
            throw new PriceFetchException("Brak bloku JSON-LD na stronie produktu " + productId);
        }
        try {
            JsonNode product = MAPPER.readTree(matcher.group(1));
            JsonNode offers = product.path("offers");
            if (offers.path("price").isMissingNode()) {
                throw new PriceFetchException("JSON-LD bez ceny dla produktu " + productId);
            }
            return new GamePrice(
                    product.path("sku").asText(productId),
                    product.path("name").asText(),
                    new BigDecimal(offers.path("price").asText()),
                    offers.path("priceCurrency").asText(),
                    checkedAt);
        } catch (PriceFetchException e) {
            throw e;
        } catch (Exception e) {
            throw new PriceFetchException("Nie udalo sie odczytac JSON-LD dla " + productId, e);
        }
    }
}
