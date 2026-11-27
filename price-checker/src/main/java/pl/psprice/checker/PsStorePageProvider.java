package pl.psprice.checker;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;

/** Pobiera strone produktu PS Store i czyta z niej cene (JSON-LD). Nie wymaga klucza ani logowania. */
public class PsStorePageProvider implements PriceProvider {

    private static final String PRODUCT_URL = "https://store.playstation.com/%s/product/%s";
    private static final int MAX_ATTEMPTS = 3;

    private final HttpClient http;
    private final Clock clock;

    public PsStorePageProvider() {
        this(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build(), Clock.systemUTC());
    }

    PsStorePageProvider(HttpClient http, Clock clock) {
        this.http = http;
        this.clock = clock;
    }

    public static String productUrl(String productId, String region) {
        return PRODUCT_URL.formatted(region, productId);
    }

    @Override
    public GamePrice fetch(String productId, String region) throws PriceFetchException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(productUrl(productId, region)))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", "Mozilla/5.0 (compatible; ps-price-monitor/0.1; hobby project)")
                .header("Accept-Language", "pl-PL,pl;q=0.9")
                .GET()
                .build();

        PriceFetchException lastError = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    return JsonLdPriceParser.parse(response.body(), productId, clock.instant());
                }
                lastError = new PriceFetchException("HTTP " + response.statusCode() + " dla " + productId);
            } catch (IOException e) {
                lastError = new PriceFetchException("Blad sieci dla " + productId, e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new PriceFetchException("Przerwano pobieranie " + productId, e);
            }
            sleepBeforeRetry(attempt);
        }
        throw lastError;
    }

    private static void sleepBeforeRetry(int attempt) {
        if (attempt == MAX_ATTEMPTS) {
            return;
        }
        try {
            Thread.sleep(1000L * attempt * attempt); // 1 s, potem 4 s
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
