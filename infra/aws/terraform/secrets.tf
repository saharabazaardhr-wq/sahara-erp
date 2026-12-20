# Generated secrets stored in AWS Secrets Manager — never in code or state output.

resource "random_password" "db" {
  length  = 24
  special = false # keep it URL/JDBC-safe
}

resource "random_password" "redis" {
  length  = 32
  special = false
}

resource "aws_secretsmanager_secret" "db" {
  name = "${var.project}/${var.env}/db-password"
}

resource "aws_secretsmanager_secret_version" "db" {
  secret_id     = aws_secretsmanager_secret.db.id
  secret_string = random_password.db.result
}

resource "aws_secretsmanager_secret" "redis" {
  name = "${var.project}/${var.env}/redis-auth"
}

resource "aws_secretsmanager_secret_version" "redis" {
  secret_id     = aws_secretsmanager_secret.redis.id
  secret_string = random_password.redis.result
}
