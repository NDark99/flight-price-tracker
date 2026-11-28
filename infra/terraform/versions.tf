terraform {
  required_version = ">= 1.10"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.80"
    }
  }

  # Stan Terraforma trzymamy w S3, zeby nie zginal z dysku i zeby GitHub Actions mogl z niego korzystac.
  # Bucket tworzymy raz recznie przez AWS CLI (patrz README, sekcja Infrastruktura).
  backend "s3" {
    bucket       = "flight-price-tracker-tfstate-862214019234"
    key          = "dev/terraform.tfstate"
    region       = "eu-north-1"
    use_lockfile = true
    encrypt      = true
  }
}
