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

variable "game_ids" {
  description = "ID produktow z PS Store do sprawdzania (etap 3; od etapu 6 lista przyjdzie z serwisu Watchlist)."
  type        = list(string)
  default = [
    "UP5155-PPSA38720_00-WELLDWELLER00000",
    "EP0002-PPSA07950_00-CODMW2CROSSGEN01",
    "EP0001-PPSA01575_00-AVATAR2DLC300000",
  ]
}

variable "store_region" {
  description = "Region sklepu PS Store w adresie URL."
  type        = string
  default     = "pl-pl"
}
