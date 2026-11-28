# Zrodlo cen lotow (etap 1)

Stan na 2026-11-27.

## Decyzja

Google Flights przez **SerpApi** (`engine=google_flights`). Darmowy plan: 250 udanych wyszukiwan miesiecznie
([cennik](https://serpapi.com/pricing)). Do potwierdzenia po zalozeniu konta: czy Google Flights jest w darmowym planie.

## Dlaczego nie inne

| Zrodlo | Stan | Powod odrzucenia |
| --- | --- | --- |
| Amadeus Self-Service | zamkniete 17.07.2026 | tylko Enterprise z umowa |
| Skyscanner, Kiwi | partnerzy biznesowi | brak dostepu dla projektu prywatnego |
| Duffel | darmowy tylko tryb testowy | fikcyjne loty i ceny |
| Scraping stron linii | mozliwy | kruchy, sprzeczny z regulaminami |

Zrodla: [zestawienie darmowych API](https://www.tripgic.com/playbook/free-travel-api/),
[zamkniecie Amadeus Self-Service](https://www.tripgic.com/playbook/amadeus-api-shutdown-migration/).

## Budzet zapytan

Kazdy dzien kazdej trasy to 1 wyszukiwanie. Caly wyjazd miesci sie w 15-30.06 przy pobycie 7-9 dni, wiec
wylot 15-23.06 (9 dat) i powrot 22-30.06 (9 dat) to 18 wyszukiwan na uruchomienie. Dwa razy w tygodniu
(pon. i czw. 9:00) daje do 10 uruchomien, czyli do 180 wyszukiwan miesiecznie z 250, z zapasem na testy reczne.
Limit `MAX_SEARCHES_PER_RUN = 20` chroni przed przypadkowym zuzyciem calego miesiaca. Harmonogram nie ponawia nieudanych uruchomien, zeby nie zuzywac limitu.

Mozliwa optymalizacja: *Google Flights Calendar* w SerpApi (jedno zapytanie = ceny dla wielu dat), do sprawdzenia.
