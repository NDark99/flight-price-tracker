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

variable "trip" {
  description = "Sledzona trasa (etap 3; od etapu 6 trasy przyjda z serwisu Trips)."
  type = object({
    origin         = string
    destination    = string
    departure_from = string
    departure_to   = string
    adults         = number
  })
  default = {
    origin         = "WAW"
    destination    = "ALC"
    departure_from = "2027-06-20"
    departure_to   = "2027-06-30"
    adults         = 1
  }
}

variable "serpapi_key_parameter" {
  description = "Nazwa parametru SSM (SecureString) z kluczem SerpApi."
  type        = string
  default     = "/flight-price-tracker/serpapi-key"
}
