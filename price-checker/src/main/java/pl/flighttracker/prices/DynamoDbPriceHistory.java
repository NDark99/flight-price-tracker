package pl.flighttracker.prices;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Tabela DynamoDB: klucz partycji {@code pk} = "WAW-ALC#2027-06-16", klucz sortowania {@code checkedAt} (ISO-8601).
 * Kazde sprawdzenie to nowy wiersz, wiec mamy pelna historie; ostatnia cena = zapytanie malejaco z limitem 1.
 */
public class DynamoDbPriceHistory implements PriceHistory {

    private final DynamoDbClient dynamo;
    private final String table;

    public DynamoDbPriceHistory(DynamoDbClient dynamo, String table) {
        this.dynamo = dynamo;
        this.table = table;
    }

    static String key(String route, LocalDate date) {
        return route + "#" + date;
    }

    @Override
    public Optional<PriceRecord> latest(String route, LocalDate departureDate) {
        var response = dynamo.query(QueryRequest.builder()
                .tableName(table)
                .keyConditionExpression("pk = :pk")
                .expressionAttributeValues(Map.of(":pk", s(key(route, departureDate))))
                .scanIndexForward(false)
                .limit(1)
                .build());
        return response.items().stream().findFirst().map(DynamoDbPriceHistory::fromItem);
    }

    @Override
    public void save(PriceRecord r) {
        dynamo.putItem(b -> b.tableName(table).item(toItem(r)));
    }

    static Map<String, AttributeValue> toItem(PriceRecord r) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("pk", s(key(r.route(), r.departureDate())));
        item.put("checkedAt", s(r.checkedAt().toString()));
        item.put("origin", s(r.origin()));
        item.put("destination", s(r.destination()));
        item.put("departureDate", s(r.departureDate().toString()));
        item.put("pricePerPerson", n(r.pricePerPerson()));
        item.put("price", n(r.price()));
        item.put("people", AttributeValue.fromN(Integer.toString(r.people())));
        item.put("currency", s(r.currency()));
        item.put("airline", s(r.airline()));
        item.put("stops", AttributeValue.fromN(Integer.toString(r.stops())));
        item.put("departs", s(r.departs()));
        return item;
    }

    static PriceRecord fromItem(Map<String, AttributeValue> item) {
        return new PriceRecord(
                str(item, "origin"), str(item, "destination"), LocalDate.parse(str(item, "departureDate")),
                Instant.parse(str(item, "checkedAt")), new BigDecimal(item.get("pricePerPerson").n()),
                new BigDecimal(item.get("price").n()), Integer.parseInt(item.get("people").n()), str(item, "currency"),
                str(item, "airline"), Integer.parseInt(item.get("stops").n()), str(item, "departs"));
    }

    private static AttributeValue s(String value) {
        return AttributeValue.fromS(value == null || value.isEmpty() ? "-" : value);
    }

    private static AttributeValue n(BigDecimal value) {
        return AttributeValue.fromN(value.toPlainString());
    }

    private static String str(Map<String, AttributeValue> item, String name) {
        AttributeValue v = item.get(name);
        return v == null || "-".equals(v.s()) ? "" : v.s();
    }
}
