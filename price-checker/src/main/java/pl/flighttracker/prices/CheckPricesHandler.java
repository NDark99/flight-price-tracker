package pl.flighttracker.prices;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import pl.flighttracker.events.BestTripFound;
import pl.flighttracker.events.PriceDropped;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.ssm.SsmClient;
import software.amazon.awssdk.services.ssm.model.GetParameterRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Lambda uruchamiana przez EventBridge Scheduler. Dla kazdej trasy i daty:
 * pobiera najtanszy lot, porownuje z poprzednia cena z historii (DynamoDB), zapisuje nowa cene
 * i publikuje {@link PriceDropped}, gdy cena spadla. Na koniec publikuje {@link BestTripFound}: najtansza pare wylot + powrot.
 */
public class CheckPricesHandler implements RequestHandler<Map<String, Object>, String> {

    private final TripConfig trip;
    private final Supplier<FlightPriceProvider> providerFactory;
    private final PriceHistory history;
    private final EventPublisher publisher;
    private final int stayMinDays;
    private final int stayMaxDays;
    private FlightPriceProvider provider; // tworzony przy pierwszym wywolaniu: klucz API nie trafia do snapshotu SnapStart

    public CheckPricesHandler() {
        this(TripConfig.fromEnv(System.getenv()),
                () -> new SerpApiPriceProvider(readApiKey(System.getenv("SERPAPI_KEY_PARAM"))),
                new DynamoDbPriceHistory(
                        DynamoDbClient.builder().httpClient(UrlConnectionHttpClient.create()).build(),
                        System.getenv("PRICE_TABLE")),
                new EventBridgePublisher(
                        EventBridgeClient.builder().httpClient(UrlConnectionHttpClient.create()).build(),
                        System.getenv("EVENT_BUS")),
                Integer.parseInt(System.getenv().getOrDefault("STAY_MIN_DAYS", "7")),
                Integer.parseInt(System.getenv().getOrDefault("STAY_MAX_DAYS", "9")));
    }

    CheckPricesHandler(TripConfig trip, Supplier<FlightPriceProvider> providerFactory, PriceHistory history,
                       EventPublisher publisher, int stayMinDays, int stayMaxDays) {
        this.trip = trip;
        this.providerFactory = providerFactory;
        this.history = history;
        this.publisher = publisher;
        this.stayMinDays = stayMinDays;
        this.stayMaxDays = stayMaxDays;
    }

    @Override
    public String handleRequest(Map<String, Object> event, Context context) {
        return run(context.getLogger()::log);
    }

    String run(Consumer<String> log) {
        if (provider == null) {
            provider = providerFactory.get();
        }
        int found = 0;
        int empty = 0;
        int failed = 0;
        int dropped = 0;
        List<PriceRecord> prices = new ArrayList<>();
        for (PriceQuery query : trip.queries()) {
            try {
                Optional<PriceQuote> quote = provider.cheapest(query);
                if (quote.isEmpty()) {
                    log.accept("{\"route\":\"%s-%s\",\"date\":\"%s\",\"result\":\"no flights\"}"
                            .formatted(query.origin(), query.destination(), query.departureDate()));
                    empty++;
                    continue;
                }
                PriceRecord current = PriceRecord.of(quote.get(), query.adults());
                Optional<PriceRecord> previous = history.latest(current.route(), current.departureDate());
                history.save(current);
                prices.add(current);
                found++;
                log.accept(("{\"route\":\"%s\",\"date\":\"%s\",\"pricePerPerson\":%s,\"previousPerPerson\":%s,"
                        + "\"people\":%d,\"currency\":\"%s\",\"airline\":\"%s\",\"stops\":%d,\"departs\":\"%s\"}")
                        .formatted(current.route(), current.departureDate(), current.pricePerPerson(),
                                previous.map(p -> p.pricePerPerson().toPlainString()).orElse("null"),
                                current.people(), current.currency(), current.airline().replace("\"", "'"),
                                current.stops(), current.departs()));
                Optional<PriceDropped> drop = PriceChange.detect(previous, current);
                if (drop.isPresent()) {
                    publisher.publish(PriceDropped.DETAIL_TYPE, drop.get());
                    dropped++;
                    log.accept("{\"event\":\"PriceDropped\",\"detail\":" + EventBridgePublisher.toJson(drop.get()) + "}");
                }
            } catch (PriceFetchException | RuntimeException e) {
                // Blad jednej daty (zrodlo cen, DynamoDB, EventBridge) nie przerywa sprawdzania pozostalych.
                log.accept("{\"route\":\"%s-%s\",\"date\":\"%s\",\"error\":\"%s\"}".formatted(query.origin(),
                        query.destination(), query.departureDate(), String.valueOf(e.getMessage()).replace("\"", "'")));
                failed++;
            }
        }
        logBestTrip(prices, log);
        return "found=%d empty=%d failed=%d dropped=%d".formatted(found, empty, failed, dropped);
    }

    private void logBestTrip(List<PriceRecord> prices, Consumer<String> log) {
        if (trip.routes().isEmpty()) {
            return;
        }
        TripConfig.Route first = trip.routes().get(0);
        BestTrip.find(prices, first.origin(), first.destination(), stayMinDays, stayMaxDays).ifPresent(best -> {
            PriceRecord out = best.outbound();
            PriceRecord back = best.inbound();
            BestTripFound event = new BestTripFound(out.origin(), out.destination(), out.departureDate(),
                    back.departureDate(), best.days(), out.people(), best.totalPerPerson(), out.pricePerPerson(),
                    back.pricePerPerson(), out.currency(), out.airline(), back.airline(), out.departs(),
                    back.departs(), out.checkedAt());
            log.accept("{\"bestTrip\":" + EventBridgePublisher.toJson(event) + "}");
            try {
                publisher.publish(BestTripFound.DETAIL_TYPE, event);
            } catch (RuntimeException e) {
                log.accept("{\"bestTrip\":\"publish failed\",\"error\":\"%s\"}"
                        .formatted(String.valueOf(e.getMessage()).replace("\"", "'")));
            }
        });
    }

    private static String readApiKey(String parameterName) {
        try (SsmClient ssm = SsmClient.builder().httpClient(UrlConnectionHttpClient.create()).build()) {
            return ssm.getParameter(GetParameterRequest.builder().name(parameterName).withDecryption(true).build())
                    .parameter().value();
        }
    }
}
