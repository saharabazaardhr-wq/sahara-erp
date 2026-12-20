# NEW, EMPTY PostgreSQL 16 — the ERP's own database. Nothing existing is touched.

resource "aws_db_subnet_group" "main" {
  name       = "${var.project}-db-subnets"
  subnet_ids = aws_subnet.private[*].id
  tags       = { Name = "${var.project}-db-subnets" }
}

resource "aws_db_instance" "main" {
  identifier     = "${var.project}-${var.env}"
  engine         = "postgres"
  engine_version = var.db_engine_version
  instance_class = var.db_instance_class

  allocated_storage     = var.db_allocated_storage
  max_allocated_storage = var.db_allocated_storage * 5 # autoscale headroom
  storage_type          = "gp3"
  storage_encrypted     = true

  db_name  = var.db_name
  username = var.db_username
  password = random_password.db.result
  port     = 5432

  db_subnet_group_name   = aws_db_subnet_group.main.name
  vpc_security_group_ids = [aws_security_group.data.id]
  multi_az               = false # set true for HA when volume justifies it

  # Backups — daily automated snapshots, 7-day retention (runbook §3)
  backup_retention_period   = 7
  backup_window             = "18:30-19:30" # UTC = 00:00-01:00 IST (store closed)
  maintenance_window        = "Sun:19:45-Sun:20:45"
  deletion_protection       = true  # guard against accidental drop
  skip_final_snapshot       = false
  final_snapshot_identifier = "${var.project}-${var.env}-final"
  apply_immediately         = false

  performance_insights_enabled = true
  tags                         = { Name = "${var.project}-postgres" }
}

resource "aws_elasticache_subnet_group" "redis" {
  name       = "${var.project}-redis-subnets"
  subnet_ids = aws_subnet.private[*].id
}

resource "aws_elasticache_replication_group" "redis" {
  replication_group_id = "${var.project}-${var.env}"
  description          = "Sahara ERP cache"
  engine               = "redis"
  engine_version       = "7.1"
  node_type            = var.redis_node_type
  num_cache_clusters   = 1
  port                 = 6379

  subnet_group_name          = aws_elasticache_subnet_group.redis.name
  security_group_ids         = [aws_security_group.data.id]
  transit_encryption_enabled = true
  at_rest_encryption_enabled = true
  auth_token                 = random_password.redis.result

  tags = { Name = "${var.project}-redis" }
}
