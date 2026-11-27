provider "aws" {
  region = var.aws_region

  default_tags {
    tags = {
      Project     = "flight-price-tracker"
      Environment = var.environment
      ManagedBy   = "terraform"
    }
  }
}
