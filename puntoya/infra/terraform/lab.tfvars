project_name = "puntoya"
env          = "lab"
aws_region   = "us-east-1"

# Cost mode (requested): public subnets, no NAT/ALB/RDS
use_public_subnets_only = true
enable_nat              = false
enable_alb              = true
enable_rds              = false

# AWS Academy lab role already exists
use_existing_instance_profile = true
# Vacio = se detecta automaticamente el perfil del rol AmazonSSMRoleForInstancesQuickSetup
# (su nombre cambia en cada reinicio del lab AWS Academy)
instance_profile_name         = ""
instance_profile_role_name    = "AmazonSSMRoleForInstancesQuickSetup"

instance_type_kafka = "t3.small"
instance_type_swarm = "t3.small"
key_name            = ""

# Keep empty to avoid opening inbound admin ports (use SSM port forwarding)
my_ip_cidr = ""

db_username = "puntoya"
db_password = "CHANGE_ME_LAB_PASSWORD"
db_name     = "puntoya"

