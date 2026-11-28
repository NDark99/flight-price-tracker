package pl.flighttracker.prices;

/** Wysylanie zdarzen do innych serwisow (Notifier) bez wiedzy, kto ich slucha. */
public interface EventPublisher {
    void publish(String detailType, Object detail);
}
