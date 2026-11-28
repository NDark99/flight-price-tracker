package pl.flighttracker.prices;

import pl.flighttracker.events.PriceDropped;

import java.util.Optional;

/** Czysta logika porownania: bez AWS, latwa do testowania. */
public final class PriceChange {

    private PriceChange() {
    }

    /** Zdarzenie tylko wtedy, gdy cena na osobe jest nizsza niz przy poprzednim sprawdzeniu. */
    public static Optional<PriceDropped> detect(Optional<PriceRecord> previous, PriceRecord current) {
        if (previous.isEmpty() || current.pricePerPerson().compareTo(previous.get().pricePerPerson()) >= 0) {
            return Optional.empty();
        }
        return Optional.of(new PriceDropped(current.route(), current.origin(), current.destination(),
                current.departureDate(), current.people(), previous.get().pricePerPerson(), current.pricePerPerson(),
                current.currency(), current.airline(), current.stops(), current.departs(), current.checkedAt()));
    }
}
