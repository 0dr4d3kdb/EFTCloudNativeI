# Terraform - PuntoYa (AWS Lab)

## Confirmación importante
- Este Terraform **no crea IAM roles**; usa un instance profile existente con `AmazonSSMManagedInstanceCore`:
  - `use_existing_instance_profile = true`
  - `instance_profile_name = ""` en `lab.tfvars`: Terraform detecta automaticamente el perfil del rol
    `instance_profile_role_name` (`AmazonSSMRoleForInstancesQuickSetup`). En AWS Academy el nombre del perfil
    (`...-SsmRoleInstanceProfile-XXXX`) cambia en cada reinicio del lab; el del rol no. No existe `LabInstanceProfile`.
- Credenciales AWS lab configuradas y validadas con `aws sts get-caller-identity`.
- Acceso a EC2 por **AWS SSM Session Manager** (no SSH).

## Modo costo (default): `lab.tfvars`
Crea solo lo necesario y destruye todo al final:
- VPC + IGW + 2 subnets públicas (2 AZ) **sin NAT**
- 4 EC2: `kafka-1`, `kafka-2`, `swarm-manager-1`, `swarm-worker-1`
- Security Groups estrictos (sin inbound público; Kafka/ZK/Swarm solo SG-a-SG)
- ALB publico (`enable_alb=true`): frontend `:80` y `:8080`, Grafana `:3000`, Kafka UI `:8081`. Sin RDS, sin NAT
- IPs privadas fijas (`kafka1_private_ip=10.0.1.161`, `kafka2_private_ip=10.0.2.5`, manager `10.0.1.242`,
  worker `10.0.2.119`) porque `kafka-aws/*.yml`, `stack.yml` y `application.yml` usan esas direcciones.

## Restricciones del lab (AWS Academy / voclabs)
- **Solo volumenes EBS `gp2`**: la politica del rol deniega `gp3` (error `ec2:RunInstances ... volume/* explicit deny`).
  Por eso `root_volume_type = "gp2"` por defecto.
- Instancias permitidas probadas: `t3.small`, `t3.medium` (`t3.large` denegada).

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

## Despliegue post-Terraform (Kafka + Swarm + stack)
Todo por SSM (`aws ssm start-session --target <ID>` o `aws ssm send-command`):

1. **kafka-1** (ZooKeeper + broker 1):
   ```bash
   sudo git clone https://github.com/0dr4d3kdb/EFTCloudNativeI.git /opt/puntoya/src
   cd /opt/puntoya/src/puntoya/infra/terraform/kafka-aws && sudo docker compose -f kafka1.yml up -d
   ```
2. **kafka-2**: igual, con `kafka2.yml`.
3. **Topics** (en kafka-1): `bash /opt/puntoya/src/puntoya/kafka/scripts/create-topics.sh kafka1:29092`
4. **Swarm** (manager). **Importante:** usar un address pool que no se solape con la VPC `10.0.0.0/16`.
   Con el pool por defecto (`10.0.0.0/8`) las overlay quedan en `10.0.1.0/24` y `10.0.2.0/24`, iguales a las
   subredes de la VPC: los contenedores no llegan a `10.0.1.161` (kafka1) y Grafana no responde al ALB (504).
   ```bash
   docker swarm init --advertise-addr 10.0.1.242 --default-addr-pool 10.20.0.0/16
   docker swarm join-token -q worker   # en el worker: docker swarm join --token <TOKEN> 10.0.1.242:2377
   ```
5. **Imagenes** (manager, desde el repo clonado en `/opt/puntoya/src/puntoya`):
   ```bash
   docker run --rm -v "$PWD/services":/src -v /root/.m2:/root/.m2 -w /src maven:3.9-eclipse-temurin-17 mvn -B -DskipTests package
   for s in bff ms-usuarios ms-catalogo ms-ventas-operaciones ms-asignacion ms-finalizacion ms-estado; do docker build -t puntoya-$s:latest services/$s; done
   docker build -t puntoya-frontend:latest frontend/react-app
   mkdir -p /opt/puntoya/deploy && cp stack.yml /opt/puntoya/deploy/ && cp -r observability /opt/puntoya/deploy/
   ```
6. **Stack**: crear `/opt/puntoya/deploy/.env` (chmod 600) con `POSTGRES_PASSWORD`, `JWT_SECRET` y
   `KAFKA_BOOTSTRAP_SERVERS='10.0.1.161:9092,10.0.2.5:9093'`, y luego:
   ```bash
   cd /opt/puntoya/deploy && . ./.env && docker stack deploy -c stack.yml puntoya
   ```

## Destruir (control de costos)
```cmd
terraform destroy -var-file=lab.tfvars
```

Después de destruir, verificar que no queden: EC2 running, RDS, ALB, NAT Gateway, EIP sin asociar, EBS huérfanos.

## Modo target (más caro, solo evidencia)
`target.tfvars` activa RDS (`enable_rds=true`). Usar solo para demo/evidencia y luego destruir.
