package pl.flighttracker.prices;

import org.junit.jupiter.api.Test;
import pl.flighttracker.events.PriceDropped;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PriceChangeTest {

    static PriceRecord record(String origin, String destination, String date, int perPerson) {
        return new PriceRecord(origin, destination, LocalDate.parse(date), Instant.parse("2026-11-28T08:00:00Z"),
                BigDecimal.valueOf(perPerson), BigDecimal.valueOf(perPerson * 4L), 4, "PLN", "Wizz Air", 0,
                date + " 07:05");
    }

    @Test
    void firstCheckPublishesNothing() {
        assertTrue(PriceChange.detect(Optional.empty(), record("WAW", "ALC", "2027-06-16", 329)).isEmpty());
    }

    @Test
    void sameOrHigherPricePublishesNothing() {
        var previous = Optional.of(record("WAW", "ALC", "2027-06-16", 329));
        assertTrue(PriceChange.detect(previous, record("WAW", "ALC", "2027-06-16", 329)).isEmpty());
        assertTrue(PriceChange.detect(previous, record("WAW", "ALC", "2027-06-16", 350)).isEmpty());
    }

    @Test
    void lowerPricePublishesPriceDropped() {
        var previous = Optional.of(record("WAW", "ALC", "2027-06-16", 329));
        PriceDropped event = PriceChange.detect(previous, record("WAW", "ALC", "2027-06-16", 299)).orElseThrow();

        assertEquals("WAW-ALC", event.route());
        assertEquals(LocalDate.parse("2027-06-16"), event.departureDate());
        assertEquals(0, BigDecimal.valueOf(329).compareTo(event.oldPricePerPerson()));
        assertEquals(0, BigDecimal.valueOf(299).compareTo(event.newPricePerPerson()));
        assertEquals(4, event.people());
    }
}
