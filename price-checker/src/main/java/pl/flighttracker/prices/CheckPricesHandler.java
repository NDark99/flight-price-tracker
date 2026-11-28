package pl.flighttracker.prices;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParameterRequest;

import java.util.Map;
import java.util.Optional;

/**
 * Lambda uruchamiana przez EventBridge Scheduler. Dla kazdej daty wylotu z okna pobiera najtanszy lot
 * i zapisuje wynik w logach (JSON). Kolejne etapy: historia w DynamoDB i zdarzenie PriceDropped.
 */
public class CheckPricesHandler implements RequestHandler<Map<String, Object>, String> {

    private final TripConfig trip = TripConfig.fromEnv(System.getenv());
    private FlightPriceProvider provider; // tworzony przy pierwszym wywolaniu: klucz API nie trafia do snapshotu SnapStart

    @Override
    public String handleRequest(Map<String, Object> event, Context context) {
        if (provider == null) {
            provider = new SerpApiPriceProvider(readApiKey(System.getenv("SERPAPI_KEY_PARAM")));
        }
        int found = 0;
        int empty = 0;
        int failed = 0;
        for (PriceQuery query : trip.queries()) {
            try {
                Optional<PriceQuote> quote = provider.cheapest(query);
                if (quote.isPresent()) {
                    PriceQuote q = quote.get();
                    context.getLogger().log(("{\"route\":\"%s-%s\",\"date\":\"%s\",\"pricePerPerson\":%s,\"people\":%d,\"price\":%s,\"currency\":\"%s\","
                            + "\"airline\":\"%s\",\"stops\":%d,\"durationMin\":%d,\"from\":\"%s\",\"departs\":\"%s\"}")
                            .formatted(q.origin(), q.destination(), q.departureDate(), q.pricePerPerson(query.adults()),
                                    query.adults(), q.price(), q.currency(),
                                    q.airline().replace("\"", "'"), q.stops(), q.durationMinutes(),
                                    q.departureAirport(), q.departureTime()));
                    found++;
                } else {
                    context.getLogger().log("{\"date\":\"%s\",\"result\":\"no flights\"}".formatted(query.departureDate()));
                    empty++;
                }
            } catch (PriceFetchException e) {
                // Blad jednej daty nie przerywa sprawdzania pozostalych.
                context.getLogger().log("{\"date\":\"%s\",\"error\":\"%s\"}".formatted(query.departureDate(), e.getMessage()));
                failed++;
            }
        }
        return "found=%d empty=%d failed=%d".formatted(found, empty, failed);
    }

    private static String readApiKey(String parameterName) {
        try (SsmClient ssm = SsmClient.builder().httpClient(UrlConnectionHttpClient.create()).build()) {
            return ssm.getParameter(GetParameterRequest.builder().name(parameterName).withDecryption(true).build())
                    .parameter().value();
        }
    }
}
