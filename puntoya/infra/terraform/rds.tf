# Optional (target mode). Disabled by default to control lab costs.
resource "aws_db_subnet_group" "main" {
  count      = var.enable_rds ? 1 : 0
  name       = "${var.project_name}-db-subnets"
  subnet_ids = [for s in aws_subnet.public : s.id]
  tags       = { Name = "${var.project_name}-db-subnets" }
}

resource "aws_db_instance" "postgres" {
  count                      = var.enable_rds ? 1 : 0
  identifier                 = "${var.project_name}-postgres"
  engine                     = "postgres"
  engine_version             = "16"
  instance_class             = "db.t4g.micro"
  allocated_storage          = 20
  db_name                    = var.db_name
  username                   = var.db_username
  password                   = var.db_password
  db_subnet_group_name       = aws_db_subnet_group.main[0].name
  vpc_security_group_ids     = [aws_security_group.rds[0].id]
  publicly_accessible        = false
  skip_final_snapshot        = true
  deletion_protection        = false
  backup_retention_period    = 0
  auto_minor_version_upgrade = true
  apply_immediately          = true
  tags                       = { Name = "${var.project_name}-postgres" }
}
