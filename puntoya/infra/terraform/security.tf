resource "aws_security_group" "swarm" {
  name        = "${var.project_name}-swarm-sg"
  description = "Swarm nodes: intra-cluster + optional admin ports (prefer SSM port-forward)"
  vpc_id      = aws_vpc.main.id

  # Swarm manager/cluster internal
  ingress {
    description = "Swarm manager"
    from_port   = 2377
    to_port     = 2377
    protocol    = "tcp"
    self        = true
  }

  ingress {
    description = "Swarm gossip tcp"
    from_port   = 7946
    to_port     = 7946
    protocol    = "tcp"
    self        = true
  }

  ingress {
    description = "Swarm gossip udp"
    from_port   = 7946
    to_port     = 7946
    protocol    = "udp"
    self        = true
  }

  ingress {
    description = "Overlay VXLAN"
    from_port   = 4789
    to_port     = 4789
    protocol    = "udp"
    self        = true
  }

  # Frontend (4200) y Grafana (3000) solo desde el SG del ALB
  dynamic "ingress" {
    for_each = var.enable_alb ? [{ port = 4200, desc = "Frontend from ALB" }, { port = 3000, desc = "Grafana from ALB" }, { port = 8081, desc = "Kafka UI from ALB" }] : []
    content {
      description     = ingress.value.desc
      from_port       = ingress.value.port
      to_port         = ingress.value.port
      protocol        = "tcp"
      security_groups = [aws_security_group.alb[0].id]
    }
  }

  # App ports - by default NOT open to internet; use SSM port forwarding.
  dynamic "ingress" {
    for_each = var.my_ip_cidr == "" ? [] : [var.my_ip_cidr]
    content {
      description = "Frontend/BFF from my IP only"
      from_port   = 8080
      to_port     = 8080
      protocol    = "tcp"
      cidr_blocks = [ingress.value]
    }
  }

  dynamic "ingress" {
    for_each = var.my_ip_cidr == "" ? [] : [var.my_ip_cidr]
    content {
      description = "Kafka UI from my IP only"
      from_port   = 8081
      to_port     = 8081
      protocol    = "tcp"
      cidr_blocks = [ingress.value]
    }
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
    description = "Egress for SSM, package install, git, image pull (no NAT mode uses IGW)"
  }

  tags = { Name = "${var.project_name}-swarm-sg" }
}

resource "aws_security_group" "kafka" {
  name        = "${var.project_name}-kafka-sg"
  description = "Kafka/ZK accessible only from swarm SG and Kafka peers"
  vpc_id      = aws_vpc.main.id

  ingress {
    description     = "Kafka from swarm"
    from_port       = 9092
    to_port         = 9093
    protocol        = "tcp"
    security_groups = [aws_security_group.swarm.id]
  }

  ingress {
    description     = "ZK from swarm"
    from_port       = 2181
    to_port         = 2181
    protocol        = "tcp"
    security_groups = [aws_security_group.swarm.id]
  }

  ingress {
    description = "Kafka inter-broker (external listener)"
    from_port   = 9092
    to_port     = 9093
    protocol    = "tcp"
    self        = true
  }

  ingress {
    description = "Kafka inter-broker (internal listener used by replicas)"
    from_port   = 29092
    to_port     = 29093
    protocol    = "tcp"
    self        = true
  }

  ingress {
    description = "ZK inter-node"
    from_port   = 2181
    to_port     = 2181
    protocol    = "tcp"
    self        = true
  }

  ingress {
    description = "ZK follower/leader"
    from_port   = 2888
    to_port     = 3888
    protocol    = "tcp"
    self        = true
  }

  dynamic "ingress" {
    for_each = var.my_ip_cidr == "" ? [] : [var.my_ip_cidr]
    content {
      description = "Optional Kafka UI/debug from my IP"
      from_port   = 8081
      to_port     = 8081
      protocol    = "tcp"
      cidr_blocks = [ingress.value]
    }
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
    description = "Egress for SSM and package/image pulls"
  }

  tags = { Name = "${var.project_name}-kafka-sg" }
}

resource "aws_security_group" "rds" {
  count       = var.enable_rds ? 1 : 0
  name        = "${var.project_name}-rds-sg"
  description = "Postgres only from swarm"
  vpc_id      = aws_vpc.main.id

  ingress {
    description     = "Postgres from swarm only"
    from_port       = 5432
    to_port         = 5432
    protocol        = "tcp"
    security_groups = [aws_security_group.swarm.id]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = { Name = "${var.project_name}-rds-sg" }
}
