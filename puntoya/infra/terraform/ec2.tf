data "aws_ami" "al2023" {
  most_recent = true
  owners      = ["amazon"]
  filter {
    name   = "name"
    values = ["al2023-ami-2023*-x86_64"]
  }
  filter {
    name   = "state"
    values = ["available"]
  }
}

data "aws_iam_instance_profiles" "ssm" {
  count     = var.use_existing_instance_profile && var.instance_profile_name == "" ? 1 : 0
  role_name = var.instance_profile_role_name
}

locals {
  common_user_data = file("${path.module}/user_data/common.sh")
  instance_profile = var.instance_profile_name != "" ? var.instance_profile_name : try(tolist(data.aws_iam_instance_profiles.ssm[0].names)[0], null)
}

resource "aws_instance" "kafka1" {
  ami                         = data.aws_ami.al2023.id
  instance_type               = var.instance_type_kafka
  subnet_id                   = aws_subnet.public[0].id
  vpc_security_group_ids      = [aws_security_group.kafka.id]
  private_ip                  = var.kafka1_private_ip
  associate_public_ip_address = true
  iam_instance_profile        = var.use_existing_instance_profile ? local.instance_profile : null
  key_name                    = var.key_name != "" ? var.key_name : null
  user_data                   = local.common_user_data

  root_block_device {
    volume_size           = 20
    volume_type           = var.root_volume_type
    delete_on_termination = true
  }

  tags = { Name = "${var.project_name}-kafka-1", Role = "kafka" }
}

resource "aws_instance" "kafka2" {
  ami                         = data.aws_ami.al2023.id
  instance_type               = var.instance_type_kafka
  subnet_id                   = aws_subnet.public[1].id
  vpc_security_group_ids      = [aws_security_group.kafka.id]
  private_ip                  = var.kafka2_private_ip
  associate_public_ip_address = true
  iam_instance_profile        = var.use_existing_instance_profile ? local.instance_profile : null
  key_name                    = var.key_name != "" ? var.key_name : null
  user_data                   = local.common_user_data

  root_block_device {
    volume_size           = 20
    volume_type           = var.root_volume_type
    delete_on_termination = true
  }

  tags = { Name = "${var.project_name}-kafka-2", Role = "kafka" }
}

resource "aws_instance" "swarm_manager" {
  ami                         = data.aws_ami.al2023.id
  instance_type               = var.manager_instance_type
  subnet_id                   = aws_subnet.public[0].id
  vpc_security_group_ids      = [aws_security_group.swarm.id]
  private_ip                  = var.manager_private_ip
  associate_public_ip_address = true
  iam_instance_profile        = var.use_existing_instance_profile ? local.instance_profile : null
  key_name                    = var.key_name != "" ? var.key_name : null
  user_data                   = local.common_user_data

  root_block_device {
    volume_size           = 25
    volume_type           = var.root_volume_type
    delete_on_termination = true
  }

  tags = { Name = "${var.project_name}-swarm-manager-1", Role = "swarm-manager" }
}

resource "aws_instance" "swarm_worker" {
  ami                         = data.aws_ami.al2023.id
  instance_type               = var.instance_type_swarm
  subnet_id                   = aws_subnet.public[1].id
  vpc_security_group_ids      = [aws_security_group.swarm.id]
  private_ip                  = var.worker_private_ip
  associate_public_ip_address = true
  iam_instance_profile        = var.use_existing_instance_profile ? local.instance_profile : null
  key_name                    = var.key_name != "" ? var.key_name : null
  user_data                   = local.common_user_data

  root_block_device {
    volume_size           = 25
    volume_type           = var.root_volume_type
    delete_on_termination = true
  }

  tags = { Name = "${var.project_name}-swarm-worker-1", Role = "swarm-worker" }
}
