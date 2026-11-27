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
