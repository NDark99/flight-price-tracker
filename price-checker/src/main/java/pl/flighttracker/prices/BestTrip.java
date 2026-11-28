package pl.flighttracker.prices;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Najtansza para wylot + powrot z pobytem od {@code minDays} do {@code maxDays} dni. */
public record BestTrip(PriceRecord outbound, PriceRecord inbound, long days, BigDecimal totalPerPerson) {

    public static Optional<BestTrip> find(List<PriceRecord> prices, String origin, String destination,
                                          int minDays, int maxDays) {
        List<PriceRecord> out = prices.stream()
                .filter(p -> p.origin().equals(origin) && p.destination().equals(destination)).toList();
        List<PriceRecord> back = prices.stream()
                .filter(p -> p.origin().equals(destination) && p.destination().equals(origin)).toList();
        return out.stream()
                .flatMap(o -> back.stream()
                        .filter(b -> {
                            long days = ChronoUnit.DAYS.between(o.departureDate(), b.departureDate());
                            return days >= minDays && days <= maxDays;
                        })
                        .map(b -> new BestTrip(o, b, ChronoUnit.DAYS.between(o.departureDate(), b.departureDate()),
                                o.pricePerPerson().add(b.pricePerPerson()))))
                .min(Comparator.comparing(BestTrip::totalPerPerson));
    }
}
