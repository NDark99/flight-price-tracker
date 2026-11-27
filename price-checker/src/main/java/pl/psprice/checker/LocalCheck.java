package pl.psprice.checker;

import java.util.List;

/**
 * Szybki test z IntelliJ: uruchom main() i zobacz aktualne ceny.
 * Mozesz podac ID produktow jako argumenty programu.
 */
public class LocalCheck {

    static final List<String> DEFAULT_GAMES = List.of(
            "UP5155-PPSA38720_00-WELLDWELLER00000",
            "EP0002-PPSA07950_00-CODMW2CROSSGEN01",
            "EP0001-PPSA01575_00-AVATAR2DLC300000");

    public static void main(String[] args) {
        List<String> ids = args.length > 0 ? List.of(args) : DEFAULT_GAMES;
        PriceProvider provider = new PsStorePageProvider();
        for (String id : ids) {
            try {
                GamePrice p = provider.fetch(id, "pl-pl");
                System.out.printf("%-60s %10s %s%n", p.name(), p.price(), p.currency());
            } catch (PriceFetchException e) {
                System.out.printf("%-60s BLAD: %s%n", id, e.getMessage());
            }
        }
    }
}
