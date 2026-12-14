project_name = "puntoya"
env          = "target"
aws_region   = "us-east-1"

# Closer to EFT/guide (higher cost). Still keeps RDS publicly_accessible=false.
use_public_subnets_only = true
enable_nat              = false
enable_alb              = false
enable_rds              = true

use_existing_instance_profile = true
instance_profile_name         = "LabInstanceProfile"

instance_type_kafka = "t3.small"
instance_type_swarm = "t3.small"
key_name            = ""
my_ip_cidr          = ""

db_username = "puntoya"
db_password = "CHANGE_ME_LAB_PASSWORD"
db_name     = "puntoya"
