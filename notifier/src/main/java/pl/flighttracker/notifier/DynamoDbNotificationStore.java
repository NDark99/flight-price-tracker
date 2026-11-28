package pl.flighttracker.notifier;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * Tabela "notifications" z jednym kluczem {@code pk}:
 * "event#&lt;id&gt;" = zdarzenie juz obsluzone (wygasa po 30 dniach przez TTL), "state#&lt;nazwa&gt;" = zapamietana cena.
 */
public class DynamoDbNotificationStore implements NotificationStore {

    private static final Duration KEEP_EVENTS = Duration.ofDays(30);

    private final DynamoDbClient dynamo;
    private final String table;
    private final Clock clock;

    public DynamoDbNotificationStore(DynamoDbClient dynamo, String table, Clock clock) {
        this.dynamo = dynamo;
        this.table = table;
        this.clock = clock;
    }

    @Override
    public boolean alreadyProcessed(String eventId) {
        return dynamo.getItem(b -> b.tableName(table).key(key("event#" + eventId)).consistentRead(true)).hasItem();
    }

    @Override
    public void markProcessed(String eventId) {
        long expiresAt = clock.instant().plus(KEEP_EVENTS).getEpochSecond();
        dynamo.putItem(b -> b.tableName(table).item(Map.of(
                "pk", AttributeValue.fromS("event#" + eventId),
                "expiresAt", AttributeValue.fromN(Long.toString(expiresAt)))));
    }

    @Override
    public Optional<BigDecimal> get(String name) {
        var item = dynamo.getItem(b -> b.tableName(table).key(key("state#" + name)).consistentRead(true)).item();
        return item == null || !item.containsKey("value") ? Optional.empty()
                : Optional.of(new BigDecimal(item.get("value").n()));
    }

    @Override
    public void put(String name, BigDecimal value) {
        dynamo.putItem(b -> b.tableName(table).item(Map.of(
                "pk", AttributeValue.fromS("state#" + name),
                "value", AttributeValue.fromN(value.toPlainString()))));
    }

    private static Map<String, AttributeValue> key(String pk) {
        return Map.of("pk", AttributeValue.fromS(pk));
    }
}
