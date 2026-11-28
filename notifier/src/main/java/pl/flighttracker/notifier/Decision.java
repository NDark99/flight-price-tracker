package pl.flighttracker.notifier;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

/**
 * Wynik oceny zdarzenia: mail (albo brak) i zmiany stanu do zapisania PO udanej wysylce.
 * Dzieki temu blad wysylki nie "zjada" alertu: ponowiona wiadomosc z SQS oceni zdarzenie jeszcze raz tak samo.
 */
public record Decision(Optional<Mail> mail, Map<String, BigDecimal> stateUpdates) {

    static Decision none() {
        return new Decision(Optional.empty(), Map.of());
    }
}
