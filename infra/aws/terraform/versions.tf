terraform {
  required_version = ">= 1.6.0"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.60"
    }
  }
  # Optional: remote state. Uncomment and set your own bucket to keep state safe.
  # backend "s3" {
  #   bucket = "sahara-erp-tfstate"
  #   key    = "erp/terraform.tfstate"
  #   region = "ap-south-1"
  # }
}

provider "aws" {
  region = var.region
  default_tags {
    tags = {
      Project   = "sahara-bazaar-erp"
      ManagedBy = "terraform"
      Env       = var.env
    }
  }
}

# CloudFront + ACM for CloudFront must be us-east-1
provider "aws" {
  alias  = "us_east_1"
  region = "us-east-1"
  default_tags {
    tags = {
      Project   = "sahara-bazaar-erp"
      ManagedBy = "terraform"
      Env       = var.env
    }
  }
}
