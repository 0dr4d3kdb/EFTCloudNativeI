# Terraform - PuntoYa (AWS Lab)

## Confirmación importante
- **LabRole / LabInstanceProfile existe** (confirmado por el usuario). Este Terraform **no crea IAM roles**; usa el instance profile existente:
  - `use_existing_instance_profile = true`
  - `instance_profile_name = "LabInstanceProfile"`
- Credenciales AWS lab configuradas y validadas con `aws sts get-caller-identity`.
- Acceso a EC2 por **AWS SSM Session Manager** (no SSH).

## Modo costo (default): `lab.tfvars`
Crea solo lo necesario y destruye todo al final:
- VPC + IGW + 2 subnets públicas (2 AZ) **sin NAT**
- 4 EC2: `kafka-1`, `kafka-2`, `swarm-manager-1`, `swarm-worker-1`
- Security Groups estrictos (sin inbound público; Kafka/ZK/Swarm solo SG-a-SG)
- Sin ALB, sin RDS, sin NAT

## Crear
```cmd
set AWS_REGION=us-east-1
aws sts get-caller-identity
cd infra\terraform
terraform init
terraform apply -var-file=lab.tfvars
terraform output
```

## Conectarse por SSM
```cmd
aws ssm start-session --target <INSTANCE_ID> --region us-east-1
```

Port forwarding (ej. BFF 8080 en manager):
```cmd
aws ssm start-session --target <MANAGER_INSTANCE_ID> --document-name AWS-StartPortForwardingSession --parameters portNumber=8080,localPortNumber=8080 --region us-east-1
```

## Destruir (control de costos)
```cmd
terraform destroy -var-file=lab.tfvars
```

Después de destruir, verificar que no queden: EC2 running, RDS, ALB, NAT Gateway, EIP sin asociar, EBS huérfanos.

## Modo target (más caro, solo evidencia)
`target.tfvars` activa RDS (`enable_rds=true`). Usar solo para demo/evidencia y luego destruir.
