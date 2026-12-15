variable "project_name" {
  type    = string
  default = "puntoya"
}

variable "env" {
  type    = string
  default = "lab"
}

variable "aws_region" {
  type    = string
  default = "us-east-1"
}

# Cost-control mode: all public subnets, no NAT, no ALB, no RDS
variable "use_public_subnets_only" {
  type    = bool
  default = true
}

variable "enable_nat" {
  type    = bool
  default = false
}

variable "enable_alb" {
  type    = bool
  default = false
}

variable "enable_rds" {
  type    = bool
  default = false
}

# LabRole / LabInstanceProfile exists in AWS Academy lab
variable "use_existing_instance_profile" {
  type    = bool
  default = true
}

variable "instance_profile_name" {
  type    = string
  default = "LabInstanceProfile"
}

variable "instance_type_kafka" {
  type    = string
  default = "t3.small"
}

variable "instance_type_swarm" {
  type    = string
  default = "t3.small"
}

variable "key_name" {
  type    = string
  default = "" # not needed when using SSM
}

# Restrict optional admin ingress to your IP; leave empty to keep closed (SSM recommended)
variable "my_ip_cidr" {
  type    = string
  default = ""
}

variable "vpc_cidr" {
  type    = string
  default = "10.0.0.0/16"
}

variable "public_subnet_cidrs" {
  type    = list(string)
  default = ["10.0.1.0/24", "10.0.2.0/24"]
}

variable "db_username" {
  type    = string
  default = "puntoya"
}

variable "db_password" {
  type      = string
  default   = "ChangeMeLabOnly123!"
  sensitive = true
}

variable "db_name" {
  type    = string
  default = "puntoya"
}

variable "manager_instance_type" {
  type    = string
  default = "t3.medium"
}

# IPs privadas fijas: kafka-aws/*.yml, stack.yml y prometheus usan estas direcciones
variable "kafka1_private_ip" {
  type    = string
  default = "10.0.1.161"
}

variable "kafka2_private_ip" {
  type    = string
  default = "10.0.2.5"
}

variable "manager_private_ip" {
  type    = string
  default = "10.0.1.242"
}

variable "worker_private_ip" {
  type    = string
  default = "10.0.2.119"
}

# La politica del lab AWS Academy (voclabs) deniega volumenes gp3; solo permite gp2
variable "root_volume_type" {
  type    = string
  default = "gp2"
}
