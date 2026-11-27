package pl.psprice.checker;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Lambda uruchamiana raz dziennie przez EventBridge Scheduler.
 * Etap 3: lista gier ze zmiennej srodowiskowej GAME_IDS, wynik tylko w logach.
 * Kolejne etapy: zapis historii w DynamoDB i publikacja PriceDropped do EventBridge.
 */
public class CheckPricesHandler implements RequestHandler<Map<String, Object>, String> {

    private final PriceProvider provider = new PsStorePageProvider();

    @Override
    public String handleRequest(Map<String, Object> event, Context context) {
        String region = System.getenv().getOrDefault("REGION_CODE", "pl-pl");
        List<String> ids = Arrays.stream(System.getenv().getOrDefault("GAME_IDS", "").split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        int ok = 0;
        int failed = 0;
        for (String id : ids) {
            try {
                GamePrice p = provider.fetch(id, region);
                context.getLogger().log("{\"productId\":\"%s\",\"name\":\"%s\",\"price\":%s,\"currency\":\"%s\"}"
                        .formatted(p.productId(), p.name().replace("\"", "'"), p.price(), p.currency()));
                ok++;
            } catch (PriceFetchException e) {
                // Blad jednej gry nie przerywa sprawdzania pozostalych.
                context.getLogger().log("{\"productId\":\"%s\",\"error\":\"%s\"}".formatted(id, e.getMessage()));
                failed++;
            }
        }
        return "checked=%d failed=%d".formatted(ok, failed);
    }
}
