# PuntoYa (EFT DSY1107) — implementación ejecutada

Implementación del encargo PuntoYa con **frontend React**, **backend Java/Spring Boot**, Kafka 2 brokers y AWS en modo **costo controlado** (creable y destruible).

## 1. Estado actual

| Capa | Estado | Detalle |
|---|---|---|
| IaC AWS | ✅ aplicado | 4 EC2 en subnets públicas, sin NAT/ALB/RDS, SG estrictos, acceso SSM |
| Docker/Swarm | ✅ listo | manager + worker unidos; apps restringidas al manager |
| Kafka | ✅ funcionando | 2 brokers + ZK, RF=2, `min.insync.replicas=2`, 5 tópicos creados |
| Backend | ✅ desarrollado y compilado | 7 módulos Maven/Spring Boot 3.3.5 (Java 17) |
| Frontend | ✅ desarrollado y compilado | React + Vite, login por roles, CRUD y estado |
| Imágenes Docker | ✅ construidas | 8 imágenes `puntoya-*:latest` |
| Despliegue Swarm | ⏳ en curso | artefactos en S3; cargo y `docker stack deploy` en manager |

IDs AWS (región `us-east-1`):
- `puntoya-kafka-1`: `i-0c4b19085f47a554d` (`10.0.1.161`)
- `puntoya-kafka-2`: `i-06dc35efe3a381fa9` (`10.0.2.5`)
- `puntoya-swarm-manager-1`: `i-05fc8243dd7c33a0c` (`10.0.1.157`)
- `puntoya-swarm-worker-1`: `i-0cc73fd5733331b43` (`10.0.2.119`)

## 2. Decisiones aplicadas (gaps declarados)

- **Sin Azure Entra ID** (no hay acceso): autenticación **JWT local** con roles `ADMIN/TIENDA/BODEGA/VENTAS`. El BFF es el límite de autenticación; sustituir por OIDC/Entra es trabajo futuro.
- **API Gateway**: el EFT lo menciona (RF-12/RF-13/prueba/rúbrica), pero en modo costo **no se despliega**. El frontend se publica en el puerto 4200 del manager y nginx hace proxy `/api -> bff:8080`.
- **Todo en subred pública** por decisión de costo: **sin NAT Gateway**, **sin ALB**, **sin RDS**. La no exposición se garantiza con **Security Groups** (SG-a-SG) y administración por **SSM** (sin SSH).
- **LabRole/LabInstanceProfile confirmado**: Terraform usa el instance profile existente.
- **Postgres** corre en contenedores dentro de Swarm (3 bases lógicas) para evitar costo RDS.

## 3. Estructura

```text
puntoya/
  infra/terraform/           # IaC AWS (create/destroy) + user_data + SVAs SSM
  infra/terraform/kafka-aws/ # compose real usado en los EC2 Kafka
  docker-compose.yml         # stack local (Kafka + 3 Postgres)
  docker-compose.kafka.yml   # Kafka local (ZK + 2 brokers + UI)
  stack.yml                  # Docker Swarm stack (apps + 3 Postgres + React)
  services/                  # Maven multi-module: common, bff, 6 microservicios
  frontend/react-app/        # React + Vite
  kafka/scripts/             # crear tópicos y evidencia de caída de broker
  tools/                     # Terraform/JDK/Maven locales (no versionar)
  docs/matriz-pruebas.md
```

## 4. Backend (Java / Spring Boot)

Desde `puntoya/services`:

```cmd
set JAVA_HOME=..\tools\jdk17\jdk-17.0.12+7
set PATH=%JAVA_HOME%\bin;..\tools\apache-maven-3.9.9\bin;%PATH%
mvn clean package -DskipTests
```

Módulos y puertos:

| Servicio | Puerto | Responsabilidad |
|---|---|---|
| `bff` | 8080 | JWT local, proxy `/api/**`, health |
| `ms-usuarios` | 8081 | Usuarios |
| `ms-catalogo` | 8082 | Tiendas y productos |
| `ms-ventas-operaciones` | 8083 | Ventas + outbox -> `ventas.creadas` |
| `ms-asignacion` | 8084 | Asigna BODEGA/TIENDA -> `ventas.asignadas` |
| `ms-finalizacion` | 8085 | Finaliza/cancela -> `ventas.finalizadas`/`canceladas` |
| `ms-estado` | 8086 | Proyección de estado + consulta |

Credenciales demo (login):

| Rol | Usuario | Password |
|---|---|---|
| ADMIN | `admin` | `admin123` |
| TIENDA | `tienda` | `tienda123` |
| BODEGA | `bodega` | `bodega123` |
| VENTAS | `ventas` | `ventas123` |

Tópicos Kafka: `ventas.creadas`, `ventas.asignadas`, `ventas.finalizadas`, `ventas.canceladas`, `ventas.dlq`.

## 5. Frontend (React)

Desde `puntoya/frontend/react-app`:

```cmd
npm install
npm run dev
```

- Dev: http://localhost:4200 (proxy Vite `/api -> localhost:8080`).
- Build: `npm run build`.
- Imagen: `docker build -t puntoya-frontend:latest .`

Pantallas: Login por rol, Dashboard, Usuarios/Tiendas, Productos, Ventas, Estado. La navigation está restringida por rol.

## 6. Infra AWS (modo costo)

```cmd
cd infra\terraform
terraform init
terraform apply -var-file=lab.tfvars
terraform output
```

Destruir al terminar:

```cmd
terraform destroy -var-file=lab.tfvars
```

Acceso por SSM:

```cmd
aws ssm start-session --target i-05fc8243dd7c33a0c --region us-east-1
```

Port forwarding BFF/Frontend:

```cmd
aws ssm start-session --target i-05fc8243dd7c33a0c --document-name AWS-StartPortForwardingSession --parameters portNumber=8080,localPortNumber=8080 --region us-east-1
aws ssm start-session --target i-05fc8243dd7c33a0c --document-name AWS-StartPortForwardingSession --parameters portNumber=4200,localPortNumber=4200 --region us-east-1
```

## 7. Kafka desplegado en AWS

Compose usado:
- `infra/terraform/kafka-aws/kafka1.yml` (ZK + broker 1, `10.0.1.161`)
- `infra/terraform/kafka-aws/kafka2.yml` (broker 2, `10.0.2.5`)

Bootstrap para servicios: `10.0.1.161:9092,10.0.2.5:9093`.

Evidencia de tópicos (RF=2, ISR completa) obtenida con `kafka-topics --describe`.

## 8. Despliegue Swarm de las imágenes

Artefactos usados en S3:
- `s3://puntoya-artifacts-471112734651/images.tar.gz`
- `s3://puntoya-artifacts-471112734651/frontend.tar.gz`
- `s3://puntoya-artifacts-471112734651/stack.yml`

En el manager (por SSM), el procedimiento es:

```bash
cd /opt/puntoya/deploy
aws s3 cp s3://puntoya-artifacts-471112734651/images.tar.gz .
aws s3 cp s3://puntoya-artifacts-471112734651/frontend.tar.gz .
aws s3 cp s3://puntoya-artifacts-471112734651/stack.yml .
tar -xzf images.tar.gz && docker load -i images.tar
tar -xzf frontend.tar.gz && docker load -i frontend.tar
export JWT_SECRET='change_this_to_a_long_random_secret_at_least_32_chars'
export POSTGRES_PASSWORD='ChangeMeLabOnly123!'
export KAFKA_BOOTSTRAP_SERVERS='10.0.1.161:9092,10.0.2.5:9093'
docker stack deploy -c stack.yml puntoya
docker service ls
```

Las apps están restringidas al manager (`node.role == manager`) para no necesitar réplica de imágenes en el worker.

## 9. Limpieza total (control de costos)

```cmd
cd infra\terraform
terraform destroy -var-file=lab.tfvars
aws s3 rm s3://puntoya-artifacts-471112734651 --recursive
aws s3api delete-bucket --bucket puntoya-artifacts-471112734651 --region us-east-1
```

Verificar en consola: sin EC2 running, RDS, ALB, NAT, EIPs ni volúmenes huérfanos.

## 10. Cumplimiento realista

Objetivo **~75-85%**, no 100%, por gaps deliberados y documentados:
- JWT local en vez de Entra ID.
- Sin API Gateway gestionado en modo costo.
- Sin subnets privadas/NAT/RDS/ALB (decisión de costo del usuario).
- Swarm funcional para demo/evidencia; hardening de producción fuera de alcance.
