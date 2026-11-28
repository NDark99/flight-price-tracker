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
    { origin = "WAW", destination = "ALC", from = "2027-06-20", to = "2027-06-30" },
    # Powrot: dopisz, gdy znamy okno dat, np.
    # { origin = "ALC", destination = "WAW", from = "2027-06-27", to = "2027-07-07" },
  ]
}

variable "adults" {
  description = "Liczba doroslych pasazerow; cena w logach jest laczna za wszystkich."
  type        = number
  default     = 4
}

variable "max_searches_per_run" {
  description = "Bezpiecznik: maks. wyszukiwan SerpApi na jedno uruchomienie (darmowy plan: 250 miesiecznie, uruchomienie co 3 dni = do 11 razy w miesiacu)."
  type        = number
  default     = 20
}

variable "serpapi_key_parameter" {
  description = "Nazwa parametru SSM (SecureString) z kluczem SerpApi."
  type        = string
  default     = "/flight-price-tracker/serpapi-key"
}
