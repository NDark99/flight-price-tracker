package pl.flighttracker.notifier;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Kiedy wysylac maila. Tryby:
 * <ul>
 *   <li>{@code DEAL} (domyslny): najlepsza para tansza o co najmniej {@code minDropPerPerson} od ostatniego maila
 *       albo pierwszy raz ponizej {@code thresholdPerPerson} ("super okazja"); pierwszy mail na start,</li>
 *   <li>{@code BEST_TRIP_CHEAPER}: najtansza para wylot + powrot potaniala od poprzedniego sprawdzenia (oraz pierwszy raz),</li>
 *   <li>{@code ANY_DROP}: cena dowolnej daty spadla o co najmniej {@code minDropPerPerson},</li>
 *   <li>{@code BEST_TRIP_BELOW}: najtansza para ponizej {@code thresholdPerPerson} (kazdy kolejny mail tylko przy nizszej cenie).</li>
 * </ul>
 */
public record AlertRule(Mode mode, BigDecimal minDropPerPerson, BigDecimal thresholdPerPerson) {

    public enum Mode { DEAL, BEST_TRIP_CHEAPER, ANY_DROP, BEST_TRIP_BELOW }

    public static AlertRule fromEnv(Map<String, String> env) {
        return new AlertRule(
                Mode.valueOf(env.getOrDefault("ALERT_MODE", "DEAL")),
                new BigDecimal(env.getOrDefault("MIN_DROP_PER_PERSON", "30")),
                new BigDecimal(env.getOrDefault("THRESHOLD_PER_PERSON", "550")));
    }
}
