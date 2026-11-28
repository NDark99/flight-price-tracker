package pl.flighttracker.notifier;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import pl.flighttracker.events.BestTripFound;
import pl.flighttracker.events.PriceDropped;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.sesv2.SesV2Client;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Lambda czytajaca kolejke SQS, do ktorej regula EventBridge kieruje zdarzenia z Price Checkera.
 * Dla kazdej wiadomosci: pomija juz obsluzone (idempotencja), decyduje o alercie, wysyla mail, oznacza jako obsluzone.
 * Nieudane wiadomosci zwraca jako "batch item failures": SQS ponowi tylko je, a po 3 probach trafia do DLQ.
 */
public class NotifierHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {

    static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final NotificationStore store;
    private final Alerts alerts;
    private final MailSender mail;

    public NotifierHandler() {
        this(new DynamoDbNotificationStore(
                        DynamoDbClient.builder().httpClient(UrlConnectionHttpClient.create()).build(),
                        System.getenv("NOTIFICATIONS_TABLE"), Clock.systemUTC()),
                AlertRule.fromEnv(System.getenv()),
                new SesMailSender(SesV2Client.builder().httpClient(UrlConnectionHttpClient.create()).build(),
                        System.getenv("MAIL_FROM"), System.getenv("MAIL_TO")));
    }

    NotifierHandler(NotificationStore store, AlertRule rule, MailSender mail) {
        this.store = store;
        this.alerts = new Alerts(rule, store);
        this.mail = mail;
    }

    @Override
    public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
        return handle(event.getRecords(), context.getLogger()::log);
    }

    SQSBatchResponse handle(List<SQSEvent.SQSMessage> messages, Consumer<String> log) {
        List<SQSBatchResponse.BatchItemFailure> failures = new ArrayList<>();
        for (SQSEvent.SQSMessage message : messages) {
            try {
                handleOne(message.getBody(), log);
            } catch (Exception e) {
                log.accept("{\"messageId\":\"%s\",\"error\":\"%s\"}".formatted(message.getMessageId(),
                        String.valueOf(e.getMessage()).replace("\"", "'")));
                failures.add(SQSBatchResponse.BatchItemFailure.builder()
                        .withItemIdentifier(message.getMessageId()).build());
            }
        }
        return SQSBatchResponse.builder().withBatchItemFailures(failures).build();
    }

    private void handleOne(String body, Consumer<String> log) throws Exception {
        JsonNode envelope = JSON.readTree(body); // pelne zdarzenie EventBridge: id, detail-type, detail
        String eventId = envelope.path("id").asText();
        String type = envelope.path("detail-type").asText();
        if (store.alreadyProcessed(eventId)) {
            log.accept("{\"event\":\"%s\",\"id\":\"%s\",\"result\":\"duplicate, skipped\"}".formatted(type, eventId));
            return;
        }
        JsonNode detail = envelope.path("detail");
        Decision decision = switch (type) {
            case BestTripFound.DETAIL_TYPE -> alerts.onBestTrip(JSON.treeToValue(detail, BestTripFound.class));
            case PriceDropped.DETAIL_TYPE -> alerts.onPriceDropped(JSON.treeToValue(detail, PriceDropped.class));
            default -> Decision.none();
        };
        Optional<Mail> toSend = decision.mail();
        if (toSend.isPresent()) {
            mail.send(toSend.get()); // najpierw wysylka; gdy sie nie uda, nic nie zapisujemy i SQS ponowi
        }
        decision.stateUpdates().forEach(store::put);
        store.markProcessed(eventId);
        log.accept("{\"event\":\"%s\",\"id\":\"%s\",\"result\":\"%s\"}".formatted(type, eventId,
                toSend.map(m -> "mail sent: " + m.subject().replace("\"", "'")).orElse("no alert")));
    }
}
