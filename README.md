# Flight Price Tracker

Sledzenie cen lotow zbudowane jako mikroserwisy na AWS. Dodajesz trase i okno dat (np. Warszawa Chopin -> Alicante,
wyjazd na 7-9 dni w drugiej polowie czerwca 2027, 4 osoby), system 2 razy w tygodniu sprawdza najtansze loty na kazda date i wysyla maila, gdy cena spadnie.

Projekt portfolio: pokazuje komunikacje miedzy serwisami (REST i zdarzenia), baze per serwis,
infrastrukture jako kod i CI/CD, przy kosztach bliskich zera.

## Architektura

| Serwis | Odpowiada za | Dane | Komunikacja |
| --- | --- | --- | --- |
| `trips` | Sledzone trasy i okna dat | DynamoDB | REST przez API Gateway, publikuje `TripAdded`, `TripRemoved` |
| `price-checker` | Najnizsze ceny na kazda date i ich historia | DynamoDB | EventBridge Scheduler, publikuje `PriceDropped`, `BestTripFound` |
| `notifier` | Mail, gdy najlepsza para wylot + powrot to okazja | DynamoDB | SQS z DLQ (regula EventBridge), wysylka przez SES |
| `events` | Wspolne kontrakty zdarzen (tylko rekordy) | - | - |

Technologie: Java 21, Maven, AWS Lambda (SnapStart), API Gateway, DynamoDB, EventBridge, SQS, SES, SSM Parameter Store,
Terraform, GitHub Actions (OIDC), CloudWatch, X-Ray.

Zrodlo cen: Google Flights przez [SerpApi](https://serpapi.com/google-flights-api), szczegoly w
[docs/price-source.md](docs/price-source.md).

## Struktura

```
events/          kontrakty zdarzen (TripAdded, TripRemoved, PriceDropped, BestTripFound)
price-checker/   pobieranie cen (SerpApi), historia (DynamoDB), PriceDropped (EventBridge), najtansza para wylot + powrot
notifier/        alerty: regula okazji (Alerts), idempotencja (DynamoDB notifications), mail przez SES
trips/           (etap 6)
infra/terraform/ infrastruktura AWS: budzet, Lambda Price Checker, harmonogram, tabela historii, szyna zdarzen
docs/            notatki i decyzje
```

## Uruchomienie lokalnie

Wymagania: JDK 21 (np. Amazon Corretto 21), Maven 3.9+, IntelliJ IDEA.

```bash
mvn verify                       # kompilacja i testy (bez zapytan do SerpApi)
```

Szybkie sprawdzenie ceny: uruchom `price-checker/src/main/java/pl/flighttracker/prices/LocalCheck.java`
ze zmienna srodowiskowa `SERPAPI_KEY` (Run -> Edit Configurations -> Environment variables).
Kazde uruchomienie zuzywa 1 wyszukiwanie z limitu.

## Infrastruktura

Region: `eu-north-1` (Sztokholm), region domowy konta AWS.

Logowanie (nowe konta AWS z Builder ID):

```powershell
aws login --profile flight-price
# Terraform (provider 5.x) nie czyta jeszcze sesji z `aws login`, wiec przekazujemy mu tymczasowe klucze:
aws configure export-credentials --profile flight-price --format powershell | Invoke-Expression
```

Jednorazowo: bucket S3 na stan Terraforma.

```powershell
$bucket = "flight-price-tracker-tfstate-862214019234"
aws s3api create-bucket --bucket $bucket --region eu-north-1 --create-bucket-configuration LocationConstraint=eu-north-1 --profile flight-price
aws s3api put-bucket-versioning --bucket $bucket --versioning-configuration Status=Enabled --profile flight-price
aws s3api put-public-access-block --bucket $bucket --public-access-block-configuration BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true --profile flight-price
```

Jednorazowo: klucz SerpApi w SSM Parameter Store (zaszyfrowany, nie trafia do repo ani do stanu Terraforma).

```powershell
$key = Read-Host "Klucz SerpApi" -AsSecureString
aws ssm put-parameter --name /flight-price-tracker/serpapi-key --type SecureString --profile flight-price `
  --value ([System.Net.NetworkCredential]::new("", $key).Password)
```

Praca z Terraformem:

```powershell
cd infra\terraform
copy example.tfvars terraform.tfvars   # wpisz swoj adres e-mail
terraform init
terraform plan
terraform apply
```

### Wdrozenie Price Checkera (etap 3)

```powershell
mvn -pl price-checker -am package          # w katalogu glownym repo
cd infra\terraform
terraform plan                            # Lambda, rola IAM, logi, harmonogram (pon. i czw. 9:00)
terraform apply

# reczne wywolanie (zuzywa do 11 wyszukiwan) i podglad logow
aws lambda invoke --function-name price-checker:live --profile flight-price out.json; type out.json
aws logs tail /aws/lambda/price-checker --since 15m --profile flight-price
aws logs tail /aws/events/flight-price-tracker --since 1d --profile flight-price   # zdarzenia z szyny (PriceDropped)
```

Ceny w logach i zdarzeniach sa **na osobe** (`pricePerPerson`); Google Flights zwraca cene laczna za wszystkich.

## Etapy

1. [x] Wybor zrodla cen
2. [x] Konto AWS, Terraform, alert budzetu, stan w S3
3. [x] Price Checker jako Lambda uruchamiana wedlug harmonogramu
4. [x] Historia cen w DynamoDB, zdarzenie `PriceDropped` na szynie EventBridge, najtansza para wylot + powrot
5. [x] Notifier: zdarzenia przez SQS z DLQ, regula "okazja", mail przez SES, idempotencja
6. [ ] Trips i kopia listy tras przez zdarzenia
7. [ ] CI/CD w GitHub Actions
8. [ ] Niezawodnosc i monitoring
9. [ ] Rozbudowa
10. [ ] Demo i opis decyzji
