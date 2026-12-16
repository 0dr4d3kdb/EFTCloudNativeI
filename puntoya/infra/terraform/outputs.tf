output "region" { value = var.aws_region }

output "kafka1_instance_id" { value = aws_instance.kafka1.id }
output "kafka2_instance_id" { value = aws_instance.kafka2.id }
output "swarm_manager_instance_id" { value = aws_instance.swarm_manager.id }
output "swarm_worker_instance_id" { value = aws_instance.swarm_worker.id }

output "kafka1_private_ip" { value = aws_instance.kafka1.private_ip }
output "kafka2_private_ip" { value = aws_instance.kafka2.private_ip }
output "swarm_manager_private_ip" { value = aws_instance.swarm_manager.private_ip }
output "swarm_worker_private_ip" { value = aws_instance.swarm_worker.private_ip }

output "ssm_start_session_examples" {
  value = {
    kafka1  = "aws ssm start-session --target ${aws_instance.kafka1.id} --region ${var.aws_region}"
    kafka2  = "aws ssm start-session --target ${aws_instance.kafka2.id} --region ${var.aws_region}"
    manager = "aws ssm start-session --target ${aws_instance.swarm_manager.id} --region ${var.aws_region}"
    worker  = "aws ssm start-session --target ${aws_instance.swarm_worker.id} --region ${var.aws_region}"
  }
}

output "rds_endpoint" {
  value       = try(aws_db_instance.postgres[0].address, null)
  description = "Null in lab-cost mode (enable_rds=false)"
}

output "alb_dns_name" {
  value       = try(aws_lb.main[0].dns_name, null)
  description = "Public ALB DNS (frontend :80, grafana :3000)"
}

output "frontend_url" {
  value       = try("http://${aws_lb.main[0].dns_name}", null)
  description = "Frontend via ALB"
}

output "grafana_url" {
  value       = try("http://${aws_lb.main[0].dns_name}:3000", null)
  description = "Grafana via ALB"
}

output "kafka_ui_url" {
  value       = try("http://${aws_lb.main[0].dns_name}:8081", null)
  description = "Kafka UI via ALB"
}

output "frontend_url_alt" {
  value       = try("http://${aws_lb.main[0].dns_name}:8080", null)
  description = "Frontend via ALB en :8080 (evita el upgrade automatico a HTTPS del navegador)"
}
