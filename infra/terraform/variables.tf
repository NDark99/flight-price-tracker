variable "aws_region" {
  description = "Region AWS (Sztokholm, region domowy konta)."
  type        = string
  default     = "eu-north-1"
}

variable "environment" {
  description = "Nazwa srodowiska."
  type        = string
  default     = "dev"
}

variable "alert_email" {
  description = "Adres na alerty budzetu i maile o cenach z Notifiera (podaj w pliku terraform.tfvars, ktory nie trafia do repo)."
  type        = string
}

variable "monthly_budget_usd" {
  description = "Miesieczny limit budzetu w USD."
  type        = string
  default     = "10"
}

variable "routes" {
  description = "Sledzone trasy w jedna strone z oknem dat wylotu (etap 3; od etapu 6 trasy przyjda z serwisu Trips). Kazdy dzien kazdej trasy to 1 wyszukiwanie SerpApi."
  type = list(object({
    origin      = string
    destination = string
    from        = string
    to          = string
  }))
  default = [
    # Caly wyjazd w drugiej polowie czerwca (15-30.06), pobyt 7-9 dni:
    # najpozniejszy wylot 23.06 (powrot 30.06), najwczesniejszy powrot 22.06 (wylot 15.06).
    { origin = "WAW", destination = "ALC", from = "2027-06-15", to = "2027-06-23" },
    { origin = "ALC", destination = "WAW", from = "2027-06-22", to = "2027-06-30" },
  ]
}

variable "adults" {
  description = "Liczba doroslych pasazerow; cena w logach jest laczna za wszystkich."
  type        = number
  default     = 4
}

variable "alert_rule" {
  description = "Kiedy Notifier wysyla mail: DEAL (najlepsza para tansza o min_drop_per_person od ostatniego maila albo pierwszy raz ponizej threshold_per_person), BEST_TRIP_CHEAPER (najlepsza para potaniala), ANY_DROP (dowolna data tansza o min_drop_per_person), BEST_TRIP_BELOW (najlepsza para ponizej threshold_per_person). Kwoty w zl na osobe."
  type = object({
    mode                 = string
    min_drop_per_person  = number
    threshold_per_person = number
  })
  default = {
    mode                 = "DEAL"
    min_drop_per_person  = 30
    threshold_per_person = 550
  }

  validation {
    condition     = contains(["DEAL", "BEST_TRIP_CHEAPER", "ANY_DROP", "BEST_TRIP_BELOW"], var.alert_rule.mode)
    error_message = "alert_rule.mode musi byc jednym z: DEAL, BEST_TRIP_CHEAPER, ANY_DROP, BEST_TRIP_BELOW."
  }
}

variable "stay_days" {
  description = "Dlugosc pobytu (dni) przy szukaniu najtanszej pary wylot + powrot."
  type        = object({ min = number, max = number })
  default     = { min = 7, max = 9 }
}

variable "max_searches_per_run" {
  description = "Bezpiecznik: maks. wyszukiwan SerpApi na jedno uruchomienie (darmowy plan: 250 miesiecznie; 2 razy w tygodniu = do 10 uruchomien, 10 x 18 = 180)."
  type        = number
  default     = 20
}

variable "schedule_expression" {
  description = "Kiedy sprawdzac ceny (czas Europe/Warsaw). Na start 2 razy w tygodniu: poniedzialek i czwartek o 9:00."
  type        = string
  default     = "cron(0 9 ? * MON,THU *)"
}

variable "serpapi_key_parameter" {
  description = "Nazwa parametru SSM (SecureString) z kluczem SerpApi."
  type        = string
  default     = "/flight-price-tracker/serpapi-key"
}
