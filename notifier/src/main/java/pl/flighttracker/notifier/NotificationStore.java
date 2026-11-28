package pl.flighttracker.notifier;

import java.math.BigDecimal;
import java.util.Optional;

/** Wlasna baza Notifiera: przetworzone zdarzenia (idempotencja) i ostatnie znane ceny najlepszej pary. */
public interface NotificationStore {

    boolean alreadyProcessed(String eventId);

    void markProcessed(String eventId);

    Optional<BigDecimal> get(String key);

    void put(String key, BigDecimal value);
}
