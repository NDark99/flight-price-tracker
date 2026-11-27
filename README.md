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

Region: `eu-north-1` (Sztokholm), region domowy konta AWS.

Logowanie (nowe konta AWS z Builder ID):

```powershell
aws login --profile ps-price
# Terraform (provider 5.x) nie czyta jeszcze sesji z `aws login`, wiec przekazujemy mu tymczasowe klucze:
aws configure export-credentials --profile ps-price --format powershell | Invoke-Expression
```

Jednorazowo: bucket S3 na stan Terraforma.

```powershell
$bucket = "ps-price-monitor-tfstate-862214019234"
aws s3api create-bucket --bucket $bucket --region eu-north-1 --create-bucket-configuration LocationConstraint=eu-north-1 --profile ps-price
aws s3api put-bucket-versioning --bucket $bucket --versioning-configuration Status=Enabled --profile ps-price
aws s3api put-public-access-block --bucket $bucket --public-access-block-configuration BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true --profile ps-price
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
mvn -pl price-checker -am package          # w katalogu glownym repo; buduje price-checker/target/*.jar
cd infra\terraform
terraform plan                             # Lambda, rola IAM, logi, harmonogram 9:00
terraform apply

# reczne wywolanie i podglad logow
aws lambda invoke --function-name ps-price-checker:live --profile ps-price out.json; type out.json
aws logs tail /aws/lambda/ps-price-checker --since 15m --profile ps-price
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
