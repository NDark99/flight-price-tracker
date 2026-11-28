package pl.flighttracker.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Price Checker publikuje po kazdym sprawdzeniu: najtansza para wylot + powrot w zadanym zakresie dlugosci pobytu.
 * Price Checker tylko podaje fakty; to Notifier decyduje, czy warto o tym napisac maila.
 */
public record BestTripFound(String origin, String destination, LocalDate outDate, LocalDate backDate, long days,
                            int people, BigDecimal totalPerPerson, BigDecimal outPerPerson, BigDecimal backPerPerson,
                            String currency, String outAirline, String backAirline, String outDeparts,
                            String backDeparts, Instant checkedAt) {
    public static final String DETAIL_TYPE = "BestTripFound";
    public static final String SOURCE = "pl.flighttracker.price-checker";
}
