package pl.flighttracker.prices;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import pl.flighttracker.events.PriceDropped;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequestEntry;

/** Publikuje zdarzenia na wlasna szyne EventBridge projektu. */
public class EventBridgePublisher implements EventPublisher {

    static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private final EventBridgeClient events;
    private final String busName;

    public EventBridgePublisher(EventBridgeClient events, String busName) {
        this.events = events;
        this.busName = busName;
    }

    @Override
    public void publish(String detailType, Object detail) {
        var response = events.putEvents(b -> b.entries(PutEventsRequestEntry.builder()
                .eventBusName(busName)
                .source(PriceDropped.SOURCE)
                .detailType(detailType)
                .detail(toJson(detail))
                .build()));
        if (response.failedEntryCount() > 0) {
            throw new IllegalStateException("EventBridge odrzucil zdarzenie: " + response.entries().get(0).errorMessage());
        }
    }

    static String toJson(Object event) {
        try {
            return JSON.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
