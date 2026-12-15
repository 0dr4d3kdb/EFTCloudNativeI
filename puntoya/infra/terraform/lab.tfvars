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
# Nueva sesion AWS Academy: no existe LabInstanceProfile; se usa el perfil SSM QuickSetup
instance_profile_name         = "c227534a5738752l19162320t1w197443182783-SsmRoleInstanceProfile-M8w2IhSiMfac"

instance_type_kafka = "t3.small"
instance_type_swarm = "t3.small"
key_name            = ""

# Keep empty to avoid opening inbound admin ports (use SSM port forwarding)
my_ip_cidr = ""

db_username = "puntoya"
db_password = "CHANGE_ME_LAB_PASSWORD"
db_name     = "puntoya"

