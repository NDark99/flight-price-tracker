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
  description = "Adres, na ktory przyjda alerty budzetu (podaj w pliku terraform.tfvars, ktory nie trafia do repo)."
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
    # Wylot w drugiej polowie czerwca, powrot po 7-9 dniach (najwczesniej 15.06 + 7, najpozniej 30.06 + 9).
    { origin = "WAW", destination = "ALC", from = "2027-06-15", to = "2027-06-30" },
    { origin = "ALC", destination = "WAW", from = "2027-06-22", to = "2027-07-09" },
  ]
}

variable "adults" {
  description = "Liczba doroslych pasazerow; cena w logach jest laczna za wszystkich."
  type        = number
  default     = 4
}

variable "max_searches_per_run" {
  description = "Bezpiecznik: maks. wyszukiwan SerpApi na jedno uruchomienie (darmowy plan: 250 miesiecznie; raz w tygodniu = do 5 uruchomien, 5 x 34 = 170)."
  type        = number
  default     = 34
}

variable "schedule_expression" {
  description = "Kiedy sprawdzac ceny (czas Europe/Warsaw). Na start raz w tygodniu, w poniedzialek o 9:00; blizej wylotu mozna czesciej przy wezszych datach."
  type        = string
  default     = "cron(0 9 ? * MON *)"
}

variable "serpapi_key_parameter" {
  description = "Nazwa parametru SSM (SecureString) z kluczem SerpApi."
  type        = string
  default     = "/flight-price-tracker/serpapi-key"
}
