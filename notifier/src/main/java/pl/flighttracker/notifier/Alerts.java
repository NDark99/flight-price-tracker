package pl.flighttracker.notifier;

import pl.flighttracker.events.BestTripFound;
import pl.flighttracker.events.PriceDropped;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;

/** Decyzja "czy wyslac maila" i jego tresc. Czysta logika: stan tylko czyta, zmiany zwraca w {@link Decision}. */
public class Alerts {

    static final String LAST_SEEN_BEST = "best-trip-last-seen";
    static final String LAST_NOTIFIED_BEST = "best-trip-last-notified";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM");

    private final AlertRule rule;
    private final NotificationStore store;

    public Alerts(AlertRule rule, NotificationStore store) {
        this.rule = rule;
        this.store = store;
    }

    public Decision onBestTrip(BestTripFound trip) {
        BigDecimal now = trip.totalPerPerson();
        switch (rule.mode()) {
            case DEAL -> {
                Optional<BigDecimal> notified = store.get(LAST_NOTIFIED_BEST);
                Map<String, BigDecimal> update = Map.of(LAST_NOTIFIED_BEST, now);
                boolean belowThreshold = now.compareTo(rule.thresholdPerPerson()) < 0;
                if (notified.isEmpty()) {
                    return new Decision(Optional.of(bestTripMail(trip, "Start śledzenia", null)), update);
                }
                BigDecimal last = notified.get();
                boolean bigDrop = last.subtract(now).compareTo(rule.minDropPerPerson()) >= 0;
                boolean firstTimeBelow = belowThreshold && last.compareTo(rule.thresholdPerPerson()) >= 0;
                if (bigDrop || firstTimeBelow) {
                    String reason = belowThreshold ? "Super okazja" : "Okazja";
                    return new Decision(Optional.of(bestTripMail(trip, reason, last)), update);
                }
                return Decision.none();
            }
            case BEST_TRIP_CHEAPER -> {
                Optional<BigDecimal> previous = store.get(LAST_SEEN_BEST);
                Map<String, BigDecimal> update = Map.of(LAST_SEEN_BEST, now);
                if (previous.isEmpty()) {
                    return new Decision(Optional.of(bestTripMail(trip, "Start śledzenia", null)), update);
                }
                if (now.compareTo(previous.get()) < 0) {
                    return new Decision(Optional.of(bestTripMail(trip, "Taniej", previous.get())), update);
                }
                return new Decision(Optional.empty(), update);
            }
            case BEST_TRIP_BELOW -> {
                Optional<BigDecimal> notified = store.get(LAST_NOTIFIED_BEST);
                boolean below = now.compareTo(rule.thresholdPerPerson()) < 0;
                boolean newLow = notified.isEmpty() || now.compareTo(notified.get()) < 0;
                if (below && newLow) {
                    return new Decision(Optional.of(bestTripMail(trip, "Poniżej " + rule.thresholdPerPerson() + " zł",
                            notified.orElse(null))), Map.of(LAST_NOTIFIED_BEST, now));
                }
                return Decision.none();
            }
            default -> {
                return Decision.none();
            }
        }
    }

    public Decision onPriceDropped(PriceDropped drop) {
        if (rule.mode() != AlertRule.Mode.ANY_DROP) {
            return Decision.none();
        }
        BigDecimal diff = drop.oldPricePerPerson().subtract(drop.newPricePerPerson());
        if (diff.compareTo(rule.minDropPerPerson()) < 0) {
            return Decision.none();
        }
        String subject = "%s %s: %s zł/os. (-%s zł)".formatted(drop.route(), day(drop.departureDate()),
                drop.newPricePerPerson(), diff);
        String body = """
                Lot %s -> %s, %s
                Cena na osobę: %s zł (było %s zł, taniej o %s zł)
                %s, wylot %s, przesiadki: %d
                Cena dla %d osób.
                """.formatted(drop.origin(), drop.destination(), drop.departureDate(), drop.newPricePerPerson(),
                drop.oldPricePerPerson(), diff, drop.airline(), drop.departs(), drop.stops(), drop.people());
        return new Decision(Optional.of(new Mail(subject, body + footer())), Map.of());
    }

    private static Mail bestTripMail(BestTripFound t, String reason, BigDecimal previous) {
        String change = previous == null ? "" : " (było %s zł, taniej o %s zł)"
                .formatted(previous, previous.subtract(t.totalPerPerson()));
        String subject = "%s: %s-%s, %s zł/os. w obie strony".formatted(reason, day(t.outDate()), day(t.backDate()),
                t.totalPerPerson());
        String body = """
                Najtańsza para wylot + powrót (%d dni):

                Razem na osobę: %s zł%s

                Wylot  %s -> %s  %s  %s  %s zł/os.
                Powrót %s -> %s  %s  %s  %s zł/os.

                Ceny dla %d osób, sprawdzone %s.
                """.formatted(t.days(), t.totalPerPerson(), change,
                t.origin(), t.destination(), t.outDeparts(), t.outAirline(), t.outPerPerson(),
                t.destination(), t.origin(), t.backDeparts(), t.backAirline(), t.backPerPerson(),
                t.people(), t.checkedAt());
        return new Mail(subject, body + footer());
    }

    private static String day(LocalDate date) {
        return date.format(DAY);
    }

    private static String footer() {
        return "\n--\nFlight Price Tracker (AWS Lambda + EventBridge + SQS + SES)\n";
    }
}
