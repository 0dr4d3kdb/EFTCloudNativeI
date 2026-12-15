resource "aws_security_group" "alb" {
  count       = var.enable_alb ? 1 : 0
  name        = "${var.project_name}-alb-sg"
  description = "Public ALB for frontend/grafana"
  vpc_id      = aws_vpc.main.id

  ingress {
    description = "HTTP frontend"
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  ingress {
    description = "Grafana"
    from_port   = 3000
    to_port     = 3000
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = { Name = "${var.project_name}-alb-sg" }
}

resource "aws_security_group_rule" "swarm_from_alb_frontend" {
  count                    = var.enable_alb ? 1 : 0
  type                     = "ingress"
  description              = "Frontend from ALB"
  from_port                = 4200
  to_port                  = 4200
  protocol                 = "tcp"
  security_group_id        = aws_security_group.swarm.id
  source_security_group_id = aws_security_group.alb[0].id
}

resource "aws_security_group_rule" "swarm_from_alb_grafana" {
  count                    = var.enable_alb ? 1 : 0
  type                     = "ingress"
  description              = "Grafana from ALB"
  from_port                = 3000
  to_port                  = 3000
  protocol                 = "tcp"
  security_group_id        = aws_security_group.swarm.id
  source_security_group_id = aws_security_group.alb[0].id
}

resource "aws_lb" "main" {
  count              = var.enable_alb ? 1 : 0
  name               = "${var.project_name}-alb"
  internal           = false
  load_balancer_type = "application"
  security_groups    = [aws_security_group.alb[0].id]
  subnets            = [for s in aws_subnet.public : s.id]
  tags               = { Name = "${var.project_name}-alb" }
}

resource "aws_lb_target_group" "frontend" {
  count    = var.enable_alb ? 1 : 0
  name     = "${var.project_name}-fe-tg"
  port     = 4200
  protocol = "HTTP"
  vpc_id   = aws_vpc.main.id
  health_check {
    path                = "/"
    protocol            = "HTTP"
    matcher             = "200-399"
    healthy_threshold   = 2
    unhealthy_threshold = 3
    interval            = 15
    timeout             = 5
  }
  tags = { Name = "${var.project_name}-fe-tg" }
}

resource "aws_lb_target_group" "grafana" {
  count    = var.enable_alb ? 1 : 0
  name     = "${var.project_name}-graf-tg"
  port     = 3000
  protocol = "HTTP"
  vpc_id   = aws_vpc.main.id
  health_check {
    path                = "/api/health"
    protocol            = "HTTP"
    matcher             = "200-399"
    healthy_threshold   = 2
    unhealthy_threshold = 3
    interval            = 15
    timeout             = 5
  }
  tags = { Name = "${var.project_name}-graf-tg" }
}

resource "aws_lb_target_group_attachment" "frontend_mgr" {
  count            = var.enable_alb ? 1 : 0
  target_group_arn = aws_lb_target_group.frontend[0].arn
  target_id        = aws_instance.swarm_manager.id
  port             = 4200
}

resource "aws_lb_target_group_attachment" "grafana_mgr" {
  count            = var.enable_alb ? 1 : 0
  target_group_arn = aws_lb_target_group.grafana[0].arn
  target_id        = aws_instance.swarm_manager.id
  port             = 3000
}

resource "aws_lb_listener" "http" {
  count             = var.enable_alb ? 1 : 0
  load_balancer_arn = aws_lb.main[0].arn
  port              = 80
  protocol          = "HTTP"
  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.frontend[0].arn
  }
}

resource "aws_lb_listener" "grafana" {
  count             = var.enable_alb ? 1 : 0
  load_balancer_arn = aws_lb.main[0].arn
  port              = 3000
  protocol          = "HTTP"
  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.grafana[0].arn
  }
}