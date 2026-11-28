package pl.flighttracker.prices;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Ceny z Google Flights przez SerpApi (https://serpapi.com/google-flights-api).
 * Kazde wywolanie to 1 wyszukiwanie z miesiecznego limitu (darmowy plan: 250).
 */
public class SerpApiPriceProvider implements FlightPriceProvider {

    private static final String ENDPOINT = "https://serpapi.com/search.json";
    private static final int MAX_ATTEMPTS = 2;

    private final HttpClient http;
    private final String apiKey;
    private final Clock clock;

    public SerpApiPriceProvider(String apiKey) {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(), apiKey, Clock.systemUTC());
    }

    SerpApiPriceProvider(HttpClient http, String apiKey, Clock clock) {
        this.http = http;
        this.apiKey = apiKey;
        this.clock = clock;
    }

    @Override
    public Optional<PriceQuote> cheapest(PriceQuery query) throws PriceFetchException {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("engine", "google_flights");
        params.put("departure_id", query.origin());
        params.put("arrival_id", query.destination());
        params.put("outbound_date", query.departureDate().toString());
        params.put("type", "2"); // 2 = w jedna strone
        params.put("adults", Integer.toString(query.adults()));
        params.put("currency", query.currency());
        params.put("hl", "pl");
        params.put("gl", "pl");
        params.put("api_key", apiKey);

        String queryString = params.entrySet().stream()
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        HttpRequest request = HttpRequest.newBuilder(URI.create(ENDPOINT + "?" + queryString))
                .timeout(Duration.ofSeconds(60))
                .GET()
                .build();

        PriceFetchException lastError = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    return SerpApiResponseParser.cheapest(response.body(), query, clock.instant());
                }
                // Klucz API nigdy nie trafia do komunikatu bledu ani logow.
                lastError = new PriceFetchException("SerpApi HTTP " + response.statusCode() + " dla " + describe(query));
                if (response.statusCode() == 401 || response.statusCode() == 429) {
                    break; // zly klucz albo wyczerpany limit: ponawianie nic nie da
                }
            } catch (IOException e) {
                lastError = new PriceFetchException("Blad sieci dla " + describe(query), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new PriceFetchException("Przerwano zapytanie " + describe(query), e);
            }
        }
        throw lastError;
    }

    private static String describe(PriceQuery q) {
        return q.origin() + "->" + q.destination() + " " + q.departureDate();
    }
}
