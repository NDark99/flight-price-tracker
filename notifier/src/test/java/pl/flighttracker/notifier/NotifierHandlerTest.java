package pl.flighttracker.notifier;

import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.Test;
import pl.flighttracker.events.BestTripFound;
import pl.flighttracker.events.PriceDropped;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotifierHandlerTest {

    static class InMemoryStore implements NotificationStore {
        final Set<String> processed = new HashSet<>();
        final Map<String, BigDecimal> state = new HashMap<>();

        public boolean alreadyProcessed(String id) { return processed.contains(id); }
        public void markProcessed(String id) { processed.add(id); }
        public Optional<BigDecimal> get(String key) { return Optional.ofNullable(state.get(key)); }
        public void put(String key, BigDecimal value) { state.put(key, value); }
    }

    static BestTripFound bestTrip(int totalPerPerson) {
        return new BestTripFound("WAW", "ALC", LocalDate.parse("2027-06-16"), LocalDate.parse("2027-06-24"), 8, 4,
                BigDecimal.valueOf(totalPerPerson), BigDecimal.valueOf(329), BigDecimal.valueOf(totalPerPerson - 329),
                "PLN", "Wizz Air", "Wizz Air", "2027-06-16 07:05", "2027-06-24 19:30",
                Instant.parse("2026-11-30T08:00:00Z"));
    }

    static SQSEvent.SQSMessage message(String eventId, String type, Object detail) throws Exception {
        String detailJson = NotifierHandler.JSON.copy().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .writeValueAsString(detail);
        SQSEvent.SQSMessage m = new SQSEvent.SQSMessage();
        m.setMessageId("msg-" + eventId);
        m.setBody("{\"version\":\"0\",\"id\":\"%s\",\"detail-type\":\"%s\",\"source\":\"pl.flighttracker.price-checker\",\"detail\":%s}"
                .formatted(eventId, type, detailJson));
        return m;
    }

    private static AlertRule rule(AlertRule.Mode mode) {
        return new AlertRule(mode, BigDecimal.valueOf(20), BigDecimal.valueOf(600));
    }

    @Test
    void dealModeIgnoresSmallMovesAndSendsOnBigDropOrSuperDeal() throws Exception {
        InMemoryStore store = new InMemoryStore();
        List<Mail> sent = new ArrayList<>();
        NotifierHandler handler = new NotifierHandler(store,
                new AlertRule(AlertRule.Mode.DEAL, BigDecimal.valueOf(30), BigDecimal.valueOf(550)), sent::add);

        handler.handle(List.of(
                message("d1", BestTripFound.DETAIL_TYPE, bestTrip(642)),   // start
                message("d2", BestTripFound.DETAIL_TYPE, bestTrip(630)),   // -12: za malo
                message("d3", BestTripFound.DETAIL_TYPE, bestTrip(615)),   // -27 od ostatniego maila: za malo
                message("d4", BestTripFound.DETAIL_TYPE, bestTrip(610)),   // -32: okazja
                message("d5", BestTripFound.DETAIL_TYPE, bestTrip(560)),   // -50: okazja
                message("d6", BestTripFound.DETAIL_TYPE, bestTrip(545)),   // -15, ale pierwszy raz < 550: super okazja
                message("d7", BestTripFound.DETAIL_TYPE, bestTrip(540))),  // -5 i juz bylo < 550: nic
                l -> { });

        assertEquals(4, sent.size());
        assertTrue(sent.get(0).subject().startsWith("Start śledzenia"), sent.get(0).subject());
        assertTrue(sent.get(1).subject().startsWith("Okazja"), sent.get(1).subject());
        assertTrue(sent.get(1).body().contains("było 642 zł, taniej o 32 zł"), sent.get(1).body());
        assertTrue(sent.get(2).subject().startsWith("Okazja"), sent.get(2).subject());
        assertTrue(sent.get(3).subject().startsWith("Super okazja"), sent.get(3).subject());
    }

    @Test
    void bestTripCheaperSendsOnFirstRunAndOnlyWhenCheaper() throws Exception {
        InMemoryStore store = new InMemoryStore();
        List<Mail> sent = new ArrayList<>();
        NotifierHandler handler = new NotifierHandler(store, rule(AlertRule.Mode.BEST_TRIP_CHEAPER), sent::add);

        handler.handle(List.of(message("e1", BestTripFound.DETAIL_TYPE, bestTrip(642))), l -> { });
        handler.handle(List.of(message("e2", BestTripFound.DETAIL_TYPE, bestTrip(650))), l -> { });
        handler.handle(List.of(message("e3", BestTripFound.DETAIL_TYPE, bestTrip(612))), l -> { });

        assertEquals(2, sent.size());
        assertTrue(sent.get(0).subject().startsWith("Start śledzenia"), sent.get(0).subject());
        assertTrue(sent.get(1).subject().contains("612 zł/os."), sent.get(1).subject());
        assertTrue(sent.get(1).body().contains("było 650 zł, taniej o 38 zł"), sent.get(1).body());
    }

    @Test
    void duplicateEventIsSkipped() throws Exception {
        InMemoryStore store = new InMemoryStore();
        List<Mail> sent = new ArrayList<>();
        NotifierHandler handler = new NotifierHandler(store, rule(AlertRule.Mode.DEAL), sent::add);
        SQSEvent.SQSMessage m = message("e1", BestTripFound.DETAIL_TYPE, bestTrip(642));

        handler.handle(List.of(m), l -> { });
        handler.handle(List.of(m), l -> { }); // SQS dostarcza "co najmniej raz"

        assertEquals(1, sent.size());
    }

    @Test
    void failedSendIsReportedAndRetriedWithoutLosingTheAlert() throws Exception {
        InMemoryStore store = new InMemoryStore();
        List<Mail> sent = new ArrayList<>();
        boolean[] sesDown = {true};
        MailSender flaky = mail -> {
            if (sesDown[0]) {
                throw new IllegalStateException("SES niedostepny");
            }
            sent.add(mail);
        };
        NotifierHandler handler = new NotifierHandler(store, rule(AlertRule.Mode.DEAL), flaky);
        SQSEvent.SQSMessage m = message("e1", BestTripFound.DETAIL_TYPE, bestTrip(642));

        SQSBatchResponse first = handler.handle(List.of(m), l -> { });
        assertEquals(1, first.getBatchItemFailures().size());
        assertEquals("msg-e1", first.getBatchItemFailures().get(0).getItemIdentifier());

        sesDown[0] = false;
        SQSBatchResponse retry = handler.handle(List.of(m), l -> { });
        assertTrue(retry.getBatchItemFailures().isEmpty());
        assertEquals(1, sent.size());
    }

    @Test
    void anyDropModeUsesMinimumDrop() throws Exception {
        InMemoryStore store = new InMemoryStore();
        List<Mail> sent = new ArrayList<>();
        NotifierHandler handler = new NotifierHandler(store, rule(AlertRule.Mode.ANY_DROP), sent::add);
        PriceDropped small = new PriceDropped("WAW-ALC", "WAW", "ALC", LocalDate.parse("2027-06-16"), 4,
                BigDecimal.valueOf(329), BigDecimal.valueOf(320), "PLN", "Wizz Air", 0, "2027-06-16 07:05",
                Instant.parse("2026-11-30T08:00:00Z"));
        PriceDropped big = new PriceDropped("WAW-ALC", "WAW", "ALC", LocalDate.parse("2027-06-16"), 4,
                BigDecimal.valueOf(329), BigDecimal.valueOf(299), "PLN", "Wizz Air", 0, "2027-06-16 07:05",
                Instant.parse("2026-11-30T08:00:00Z"));

        handler.handle(List.of(message("d1", PriceDropped.DETAIL_TYPE, small),
                message("d2", PriceDropped.DETAIL_TYPE, big),
                message("b1", BestTripFound.DETAIL_TYPE, bestTrip(612))), l -> { });

        assertEquals(1, sent.size());
        assertTrue(sent.get(0).subject().contains("299 zł/os. (-30 zł)"), sent.get(0).subject());
    }

    @Test
    void thresholdModeSendsOnlyBelowAndOnlyNewLows() throws Exception {
        InMemoryStore store = new InMemoryStore();
        List<Mail> sent = new ArrayList<>();
        NotifierHandler handler = new NotifierHandler(store, rule(AlertRule.Mode.BEST_TRIP_BELOW), sent::add);

        handler.handle(List.of(message("b1", BestTripFound.DETAIL_TYPE, bestTrip(642)),
                message("b2", BestTripFound.DETAIL_TYPE, bestTrip(590)),
                message("b3", BestTripFound.DETAIL_TYPE, bestTrip(590)),
                message("b4", BestTripFound.DETAIL_TYPE, bestTrip(575))), l -> { });

        assertEquals(2, sent.size());
    }
}
