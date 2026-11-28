package pl.flighttracker.prices;

import java.util.Optional;

/**
 * Zrodlo cen lotow. Interfejs pozwala podmienic dostawce (dzis SerpApi / Google Flights)
 * albo w testach uzyc atrapy, bez zmian w reszcie kodu.
 */
public interface FlightPriceProvider {

    /** @return najtansza oferta albo pusty wynik, gdy w tym dniu nie ma lotow */
    Optional<PriceQuote> cheapest(PriceQuery query) throws PriceFetchException;
}
