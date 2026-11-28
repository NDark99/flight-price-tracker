package pl.flighttracker.prices;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Jeden wpis w historii cen: najtanszy lot na dana trase i date w chwili sprawdzenia. */
public record PriceRecord(String origin, String destination, LocalDate departureDate, Instant checkedAt,
                          BigDecimal pricePerPerson, BigDecimal price, int people, String currency,
                          String airline, int stops, String departs) {

    public static PriceRecord of(PriceQuote q, int people) {
        return new PriceRecord(q.origin(), q.destination(), q.departureDate(), q.checkedAt(),
                q.pricePerPerson(people), q.price(), people, q.currency(), q.airline(), q.stops(), q.departureTime());
    }

    public String route() {
        return origin + "-" + destination;
    }
}
