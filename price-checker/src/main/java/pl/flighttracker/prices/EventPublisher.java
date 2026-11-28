package pl.flighttracker.prices;

import pl.flighttracker.events.PriceDropped;

/** Wysylanie zdarzen do innych serwisow (Notifier) bez wiedzy, kto ich slucha. */
public interface EventPublisher {
    void publish(PriceDropped event);
}
