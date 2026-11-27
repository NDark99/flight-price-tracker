package pl.psprice.checker;

/**
 * Zrodlo cen. Dzieki interfejsowi mozemy podmienic zrodlo (strona PS Store, PlatPrices API)
 * albo w testach uzyc atrapy, bez zmiany reszty kodu.
 */
public interface PriceProvider {

    /**
     * @param productId np. "UP5155-PPSA38720_00-WELLDWELLER00000"
     * @param region    np. "pl-pl"
     */
    GamePrice fetch(String productId, String region) throws PriceFetchException;
}
