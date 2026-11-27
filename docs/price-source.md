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

Okno 20-30.06.2027 to 11 dat wylotu. 1 wyszukiwanie na date co 2 dni = ok. 165 wyszukiwan miesiecznie,
z zapasem ok. 85 na testy reczne. Limit na jedno uruchomienie (`MAX_SEARCHES_PER_RUN`) chroni przed przypadkowym
zuzyciem calego miesiaca. Harmonogram nie ponawia nieudanych uruchomien, zeby nie zuzywac limitu.

Mozliwa optymalizacja: *Google Flights Calendar* w SerpApi (jedno zapytanie = ceny dla wielu dat), do sprawdzenia.
