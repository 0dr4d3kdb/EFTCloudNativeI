# PuntoYa (EFT DSY1107) Ã¢â‚¬â€ entrega reproducible

Sistema de ventas con arquitectura de microservicios, Kafka y despliegue en Docker Swarm (AWS EC2).  
Estado: demo funcional E2E verificada (modo lab/costo).

## Componentes
- `puntoya/frontend/react-app`: SPA React/Vite (login + compra + consulta estado).
- `puntoya/services/bff`: BFF Spring Boot (JWT propio, proxy/orquestaciÃƒÂ³n, sin lÃƒÂ³gica de dominio de negocio).
- `puntoya/services/ms-usuarios`: usuarios/roles (base).
- `puntoya/services/ms-catalogo`: catÃƒÂ¡logo/productos.
- `puntoya/services/ms-ventas-operaciones`: **validador/ingesta** (valida, persiste venta, Outbox, publica `VENTA_CREADA`).
- `puntoya/services/ms-asignacion`: negocio (asigna ÃƒÂ¡rea, publica `VENTA_ASIGNADA`).
- `puntoya/services/ms-finalizacion`: negocio (finaliza/cancela, publica `VENTA_FINALIZADA/CANCELADA`).
- `puntoya/services/ms-estado`: proyecciÃƒÂ³n de lectura (`venta_estado`) para consulta.
- `puntoya/services/common`: DTOs compartidos.
- `puntoya/infra/terraform`: IaC AWS (VPC/subnets/SG/EC2; modo lab con RDS/APIGW desactivados por costo).
- `puntoya/kafka/scripts`: creaciÃƒÂ³n de topics / demo.
- `puntoya/stack.yml`: despliegue Swarm.

## DocumentaciÃƒÂ³n clave
- Arquitectura: `puntoya/docs/arquitectura.md`
- ADR separaciÃƒÂ³n validador/negocio: `puntoya/docs/adr-001-separacion-ms-validador-negocio.md`
- Contrato de eventos + estados/transiciÃƒÂ³n: `puntoya/docs/contrato-eventos.md`
- Matriz de pruebas/evidencias: `puntoya/docs/matriz-pruebas.md`
- Evidencias: `puntoya/docs/evidencia/`

## Requisitos
- Java 17 + Maven 3.9+
- Node 20+ (frontend)
- Docker / Docker Compose
- AWS CLI + credenciales de lab (para despliegue AWS)

## 1) Build local (reproducible)
```bash
# Backend (desde puntoya/services)
cd puntoya/services
mvn -B -DskipTests package

# Frontend
cd ../frontend/react-app
npm ci
npm run build
```

## 2) EjecuciÃƒÂ³n local (docker-compose)
```bash
cd puntoya
# configurar variables (NO usar secretos reales en repositorio)
cp .env.example .env
# editar .env: POSTGRES_PASSWORD y JWT_SECRET

docker compose -f docker-compose.yml up -d --build
```
BFF: `http://localhost:8080` Ã‚Â· Frontend: `http://localhost:4200`.

## 3) Despliegue AWS (Swarm, modo lab/costo)
> Requiere infraestructura creada por Terraform (`puntoya/infra/terraform`, ver su README) y acceso por AWS SSM.

Variables de despliegue (ejemplo; definir en shell/SSM, no commitear):
```bash
export POSTGRES_PASSWORD='CHANGE_ME_LAB_ONLY'
export JWT_SECRET='CHANGE_ME_MIN_32_CHARS_RANDOM'
export KAFKA_BOOTSTRAP_SERVERS='10.0.2.5:9093'   # estado actual lab
```
Despliegue (en manager, por SSM):
```bash
cd /opt/puntoya/deploy
docker stack deploy -c stack.yml puntoya
docker service ls
```

## 4) Smoke test / demo E2E
```bash
# login (JWT propio)
TOKEN=$(curl -s -X POST http://<BFF_HOST>:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"ventas","password":"ventas123","role":"VENTAS"}' | python3 -c "import sys,json; print(json.load(sys.stdin)['token'])")

# crear venta
curl -s -X POST http://<BFF_HOST>:8080/api/ventas \
  -H 'Content-Type: application/json' -H "Authorization: Bearer $TOKEN" \
  -d '{"productoId":1,"tiendaId":1,"cantidad":1,"monto":49990,"cancelada":false}'

# consultar estado (esperar procesamiento async)
curl -s http://<BFF_HOST>:8080/api/estado -H "Authorization: Bearer $TOKEN"
```
Resultado esperado: venta en `FINALIZADA` con `areaAsignada`.

## 5) Kafka (topics)
Scripts: `kafka/scripts/create-topics.sh` y `create-topics.ps1`.
Topics: `ventas.creadas`, `ventas.asignadas`, `ventas.finalizadas`, `ventas.canceladas`, `ventas.dlq`.

## Seguridad / secretos
- **No se incluyen secretos reales** en el repositorio.
- Usar variables de entorno (`POSTGRES_PASSWORD`, `JWT_SECRET`). Los valores `ChangeMe...` presentes en ejemplos/defaults son **solo placeholders de laboratorio** y deben reemplazarse.
- `.env`, estados Terraform y artefactos sensibles estÃƒÂ¡n ignorados por `.gitignore`.
- Acceso administrativo por **AWS SSM** (sin SSH pÃƒÂºblico).

## Gaps conocidos (modo lab/costo)
- AutenticaciÃƒÂ³n JWT propio (sin Entra ID / PKCE / API Gateway authorizer).
- ALB publico (Terraform) -> frontend (:80) y Grafana (:3000). BFF detras de frontend/nginx. Red en subred publica + SG (sin aislamiento privado completo).
- Kafka operando con 1 broker activo (`kafka2`) por incidencia de conectividad; `min.insync.replicas=1` en lab.
- Observabilidad: Prometheus + Grafana (Spring Actuator /actuator/prometheus, 6/7 targets UP). Loki/Alloy pendiente (alternativa equivalente). Tests mu00ednimos JUnit (5).

## Evidencia de evaluaciÃƒÂ³n
Ver `puntoya/docs/matriz-pruebas.md` y `puntoya/docs/evidencia/` (auth vÃƒÂ¡lida/invÃƒÂ¡lida, flujo compra, lag/ISR, escala/recuperaciÃƒÂ³n, capturas de red/SSM).



