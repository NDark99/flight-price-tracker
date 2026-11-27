# Sprawdzenie zrodla cen (etap 1)

Data sprawdzenia: 2026-11-27, region `pl-pl`.

## Wynik

Strona produktu PS Store (`https://store.playstation.com/pl-pl/product/<ID>`) zawiera blok
`<script id="mfe-jsonld-tags" type="application/ld+json">` w standardzie schema.org/Product.
Jest w nim nazwa, ID produktu (`sku`) i **aktualna cena** (po promocji) z waluta.
Nie trzeba klucza API, logowania ani nieoficjalnego GraphQL.

| Gra | ID produktu | Cena teraz | Cena bazowa |
| --- | --- | --- | --- |
| Well Dweller | UP5155-PPSA38720_00-WELLDWELLER00000 | 89,00 zl | 89,00 zl |
| Call of Duty: Modern Warfare II - Zestaw Miedzygeneracyjny | EP0002-PPSA07950_00-CODMW2CROSSGEN01 | 349,00 zl | 349,00 zl |
| Rozszerzenie Z popiolow - Avatar: Frontiers of Pandora | EP0001-PPSA01575_00-AVATAR2DLC300000 | 68,40 zl | 114,00 zl (promocja -40%, do ok. 30.11.2026) |

Przyklad bloku JSON-LD:

```json
{"@context":"http://schema.org","@type":"Product","name":"Well Dweller","sku":"UP5155-PPSA38720_00-WELLDWELLER00000",
 "offers":{"@type":"Offer","price":89,"priceCurrency":"PLN"}}
```

## Dodatkowe dane

W danych strony (skrypty `application/json`) sa tez pola `basePriceValue`, `discountedValue` (w groszach),
`currencyCode` i `endTime` promocji. Mozna z nich pozniej pokazac "cena bazowa / promocja do kiedy",
ale ten format jest wewnetrzny i bardziej podatny na zmiany niz JSON-LD.

## Ryzyka i zapas

- Sony moze zmienic strone albo blokowac zapytania z adresow chmurowych (AWS). Trzeba to sprawdzic
  po pierwszym wdrozeniu Lambdy; zapytania wysylamy raz dziennie, wiec ruch jest minimalny.
- Zapasowe zrodlo: PlatPrices API (darmowy plan, 1000 zapytan/mies., klucz mailowo) jako druga
  implementacja interfejsu `PriceProvider`.
