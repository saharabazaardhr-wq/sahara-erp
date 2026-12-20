variable "region" {
  description = "AWS region for the ERP stack"
  type        = string
  default     = "ap-south-1" # Mumbai
}

variable "env" {
  description = "Environment name"
  type        = string
  default     = "prod"
}

variable "project" {
  type    = string
  default = "sahara-erp"
}

# ---- Domain / hostnames ----
variable "root_domain" {
  description = "Your registered domain (DNS managed anywhere)"
  type        = string
  default     = "saharabazaar.co.in"
}

variable "api_host" {
  type    = string
  default = "api.saharabazaar.co.in"
}

variable "admin_host" {
  type    = string
  default = "erp.saharabazaar.co.in"
}

variable "portal_host" {
  type    = string
  default = "order.saharabazaar.co.in"
}

# ---- Database ----
variable "db_name" {
  type    = string
  default = "serp"
}

variable "db_username" {
  type    = string
  default = "serp_app"
}

variable "db_instance_class" {
  type    = string
  default = "db.t4g.micro"
}

variable "db_allocated_storage" {
  type    = number
  default = 20
}

variable "db_engine_version" {
  type    = string
  default = "16.4"
}

# ---- Redis ----
variable "redis_node_type" {
  type    = string
  default = "cache.t4g.micro"
}

# ---- Backend / ECS ----
variable "backend_cpu" {
  type    = number
  default = 512 # 0.5 vCPU
}

variable "backend_memory" {
  type    = number
  default = 1024 # 1 GB
}

variable "backend_desired_count" {
  type    = number
  default = 0 # start at 0; scale up after the image is pushed (runbook Stage C)
}

variable "backend_image_tag" {
  type    = string
  default = "latest"
}

# ---- OIDC (staff login) ----
variable "oidc_issuer_uri" {
  description = "OIDC issuer URL for the backend resource server (Cognito/Keycloak/Auth0)"
  type        = string
  default     = "https://REPLACE-ME-oidc-issuer"
}

# ---- Networking ----
variable "vpc_cidr" {
  type    = string
  default = "10.42.0.0/16"
}
