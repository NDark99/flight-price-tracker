# PS Price Monitor

Monitor cen gier z PlayStation Store zbudowany jako mikroserwisy na AWS. Dodajesz gry do obserwowanych,
system raz dziennie sprawdza ich ceny i wysyla maila, gdy cena spadnie.

Projekt portfolio: celem jest pokazanie komunikacji miedzy serwisami (REST i zdarzenia), bazy per serwis,
infrastruktury jako kodu i CI/CD, przy kosztach bliskich zera.

## Architektura

| Serwis | Odpowiada za | Dane | Komunikacja |
| --- | --- | --- | --- |
| `watchlist` | Lista obserwowanych gier | DynamoDB | REST przez API Gateway, publikuje `GameAdded`, `GameRemoved` |
| `price-checker` | Codzienne pobieranie cen i historia | DynamoDB | EventBridge Scheduler, publikuje `PriceDropped` |
| `notifier` | Mail o spadku ceny | DynamoDB | SQS z DLQ, wysylka przez SES |
| `events` | Wspolne kontrakty zdarzen (tylko rekordy) | - | - |

Technologie: Java 21, Maven, AWS Lambda (SnapStart), API Gateway, DynamoDB, EventBridge, SQS, SES,
Terraform, GitHub Actions (OIDC), CloudWatch, X-Ray.

Zrodlo cen: blok JSON-LD (schema.org/Product) na stronie produktu PS Store, szczegoly w
[docs/price-source-check.md](docs/price-source-check.md).

## Struktura

```
events/          kontrakty zdarzen (GameAdded, GameRemoved, PriceDropped)
price-checker/   pobieranie cen: PriceProvider, PsStorePageProvider, Lambda CheckPricesHandler
notifier/        (etap 5)
watchlist/       (etap 6)
infra/terraform/ infrastruktura AWS, na razie alert budzetu
docs/            notatki i decyzje
```

## Uruchomienie lokalnie

Wymagania: JDK 21 (np. Amazon Corretto 21), Maven 3.9+, IntelliJ IDEA.

```bash
mvn verify                       # kompilacja i testy
```

Szybkie sprawdzenie cen: w IntelliJ uruchom `price-checker/src/main/java/pl/psprice/checker/LocalCheck.java`.

## Infrastruktura

```bash
cd infra/terraform
cp example.tfvars terraform.tfvars   # wpisz swoj adres e-mail
terraform init
terraform plan
terraform apply
```

## Etapy

1. [x] Sprawdzenie zrodla cen
2. [ ] Konto AWS, Terraform, alert budzetu, SES
3. [ ] Price Checker jako Lambda uruchamiana codziennie
4. [ ] CI/CD w GitHub Actions
5. [ ] Notifier i pierwsze zdarzenie przez EventBridge i SQS
6. [ ] Watchlist i kopia listy gier przez zdarzenia
7. [ ] Niezawodnosc i monitoring
8. [ ] Rozbudowa
9. [ ] Demo i opis decyzji
