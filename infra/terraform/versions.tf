terraform {
  required_version = ">= 1.9"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.80"
    }
  }

  # Etap 2: po utworzeniu bucketu S3 na stan odkomentuj i uruchom `terraform init -migrate-state`.
  # backend "s3" {
  #   bucket       = "ps-price-monitor-tfstate-<twoj-unikalny-sufiks>"
  #   key          = "dev/terraform.tfstate"
  #   region       = "eu-central-1"
  #   use_lockfile = true
  # }
}
