output "region" {
  value = var.region
}

output "db_endpoint" {
  description = "RDS Postgres host (private)"
  value       = aws_db_instance.main.address
}

output "db_jdbc_url" {
  value = local.db_url
}

output "redis_endpoint" {
  value = aws_elasticache_replication_group.redis.primary_endpoint_address
}

output "ecr_repository_url" {
  description = "Push the backend image here"
  value       = aws_ecr_repository.backend.repository_url
}

output "alb_dns_name" {
  description = "Point api.<domain> CNAME/ALIAS at this"
  value       = aws_lb.api.dns_name
}

output "api_cert_validation" {
  description = "DNS records to add to validate the API ACM cert"
  value       = aws_acm_certificate.api.domain_validation_options
}

output "admin_bucket" {
  value = aws_s3_bucket.web["admin"].id
}

output "portal_bucket" {
  value = aws_s3_bucket.web["portal"].id
}

output "admin_cdn_domain" {
  description = "Point erp.<domain> CNAME at this"
  value       = aws_cloudfront_distribution.web["admin"].domain_name
}

output "portal_cdn_domain" {
  description = "Point order.<domain> CNAME at this"
  value       = aws_cloudfront_distribution.web["portal"].domain_name
}

output "admin_cdn_id" {
  value = aws_cloudfront_distribution.web["admin"].id
}

output "portal_cdn_id" {
  value = aws_cloudfront_distribution.web["portal"].id
}

output "web_cert_validation" {
  description = "DNS records to add to validate the web (CloudFront) ACM certs"
  value       = { for k, c in aws_acm_certificate.web : k => c.domain_validation_options }
}

output "ecs_cluster" {
  value = aws_ecs_cluster.main.name
}

output "db_secret_name" {
  value = aws_secretsmanager_secret.db.name
}

output "redis_secret_name" {
  value = aws_secretsmanager_secret.redis.name
}
