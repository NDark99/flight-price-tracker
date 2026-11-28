package pl.flighttracker.prices;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.flighttracker.prices.PriceChangeTest.record;

class EventBridgePublisherTest {

    @Test
    void serializesDatesAsIsoStrings() {
        var event = PriceChange.detect(Optional.of(record("WAW", "ALC", "2027-06-16", 329)),
                record("WAW", "ALC", "2027-06-16", 299)).orElseThrow();

        String json = EventBridgePublisher.toJson(event);

        assertTrue(json.contains("\"departureDate\":\"2027-06-16\""), json);
        assertTrue(json.contains("\"checkedAt\":\"2026-11-28T08:00:00Z\""), json);
        assertTrue(json.contains("\"newPricePerPerson\":299"), json);
    }
}
