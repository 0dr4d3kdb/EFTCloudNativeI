# PuntoYa - Backend Services (EFT Cloud Native)

Backend Java 17 + Spring Boot 3.3.5 (Maven multi-module) para el proyecto PuntoYa.

## Módulos

| Módulo | Puerto | Descripción |
|---|---:|---|
| `common` | - | Utilidades compartidas: JWT (HMAC-SHA256), filtro de autenticación, DTOs/constantes |
| `bff` | 8080 | API pública, login local JWT, proxy a microservicios |
| `ms-usuarios` | 8081 | Gestión de usuarios demo |
| `ms-catalogo` | 8082 | Tiendas y productos |
| `ms-ventas-operaciones` | 8083 | Crea ventas + outbox `ventas.creadas` |
| `ms-asignacion` | 8084 | Consume `ventas.creadas`, asigna área, publica `ventas.asignadas` |
| `ms-finalizacion` | 8085 | Consume `ventas.asignadas`, publica `ventas.finalizadas`/`ventas.canceladas` |
| `ms-estado` | 8086 | Proyección de estado de ventas (CQRS read model) |

## Requisitos
- Java 17
- Maven 3.9+
- Docker (opcional, para Kafka/PostgreSQL/Swarm)

## Compilar

Desde este directorio (`puntoya/services`):

```bash
mvn clean package -DskipTests
```

Genera los JARs en `*/target/*.jar`.

## Ejecutar local (perfil `local`, H2 en memoria)

El perfil por defecto es `local` (H2). Kafka debe estar disponible para los servicios que publican/consumen.

Kafka local esperado (según guía): `localhost:9092,localhost:9093`.

Ejemplo (en terminales separadas):

```bash
mvn -pl ms-usuarios spring-boot:run
mvn -pl ms-catalogo spring-boot:run
mvn -pl ms-ventas-operaciones spring-boot:run
mvn -pl ms-asignacion spring-boot:run
mvn -pl ms-finalizacion spring-boot:run
mvn -pl ms-estado spring-boot:run
mvn -pl bff spring-boot:run
```

> Nota: `ms-asignacion`, `ms-finalizacion`, `ms-estado` y `ms-ventas-operaciones` requieren Kafka. Los demás pueden levantar sin Kafka.

## Ejecutar con PostgreSQL (perfil `swarm`)

Configurar variables (ver `.env.example` en la raíz del repo):

- `DB_HOST` (ej. `10.0.1.172`)
- `DB_PORT` (ej. `5432`)
- `DB_NAME` (ej. `puntoya`)
- `DB_USER` (ej. `puntoya`)
- `DB_PASSWORD` (ej. `puntoya123`)
- `SPRING_PROFILES_ACTIVE=swarm`

## Variables de entorno

### Comunes
- `SERVER_PORT` (opcional, cada servicio tiene default)
- `SPRING_PROFILES_ACTIVE` = `local` (default) | `swarm`
- `JWT_SECRET` = secreto HMAC-SHA256 para firmar/validar JWT.
  - **Default DEV (solo local):** `puntoya-dev-secret-change-me-32bytes-minimo-123456`
  - **En despliegue real:** definir un secreto fuerte por entorno.
- `JWT_EXPIRATION_SECONDS` (default `28800` = 8h)

### Kafka
- `KAFKA_BOOTSTRAP_SERVERS`
  - **Swarm/AWS (default):** `10.0.1.161:9092,10.0.2.5:9093`
  - **Local:** `localhost:9092,localhost:9093`

### Base de datos (perfil `swarm`)
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`

### BFF (ruteo a microservicios)
- `USUARIOS_URL` (default `http://localhost:8081`)
- `CATALOGO_URL` (default `http://localhost:8082`)
- `VENTAS_URL` (default `http://localhost:8083`)
- `ESTADO_URL` (default `http://localhost:8086`)

En Docker Swarm se usan nombres de servicio, por ejemplo:
`USUARIOS_URL=http://ms-usuarios:8081`, etc.

## Autenticación (JWT local, sin Azure Entra ID)

> **Brecha documentada:** el encargo original menciona Azure Entra ID. Esta implementación usa **JWT local** para simplificar el despliegue del laboratorio. El diseño deja el BFF como punto de autenticación para poder reemplazarlo por Entra ID/OIDC en el futuro.

### Login (BFF)
`POST /api/auth/login`

Body:
```json
{ "username": "admin", "password": "admin123", "role": "ADMIN" }
```

Respuesta:
```json
{ "token": "<jwt>", "role": "ADMIN", "username": "admin" }
```

El token debe enviarse como `Authorization: Bearer <jwt>`.

### Usuarios demo (seed)
| Usuario | Password | Rol |
|---|---|---|
| `admin` | `admin123` | `ADMIN` |
| `tienda` | `tienda123` | `TIENDA` |
| `bodega` | `bodega123` | `BODEGA` |
| `ventas` | `ventas123` | `VENTAS` |

Roles permitidos: `ADMIN`, `TIENDA`, `BODEGA`, `VENTAS`.

### Comportamiento de seguridad
- **BFF:** exige JWT en todo `/api/**` excepto `/api/auth/login`. `/api/health` es público.
- **Microservicios:** validan JWT cuando llega `Authorization: Bearer ...`. Permiten llamadas internas sin Authorization (para comunicación service-to-service dentro de la red del stack). Esto mantiene seguridad en el borde (BFF) y compatibilidad interna.

## Endpoints principales

### BFF (8080)
- `POST /api/auth/login` (público)
- `GET /api/health` (público)
- `GET/POST /api/usuarios/**` -> ms-usuarios
- `GET/POST /api/tiendas/**` -> ms-catalogo
- `GET/POST /api/productos/**` -> ms-catalogo
- `POST /api/ventas` -> ms-ventas-operaciones
- `GET /api/estado/**` -> ms-estado

### Microservicios (internos)
- `ms-usuarios`: `GET /usuarios`, `POST /usuarios`
- `ms-catalogo`: `GET/POST /tiendas`, `GET/POST /productos`
- `ms-ventas-operaciones`: `POST /ventas`, `GET /ventas`
- `ms-estado`: `GET /estado`, `GET /estado/{ventaId}`

## Flujo Kafka (eventos)

Tópicos:
- `ventas.creadas` (ms-ventas-operaciones -> outbox publisher)
- `ventas.asignadas` (ms-asignacion)
- `ventas.finalizadas` (ms-finalizacion)
- `ventas.canceladas` (ms-finalizacion, cuando el payload indica cancelación)
- `ventas.dlq` (errores de consumo)

### Patrón Outbox (ms-ventas-operaciones)
1. `POST /ventas` inserta `ventas` + `outbox` en la **misma transacción**.
2. Un `@Scheduled` publica filas `PENDIENTE` a `ventas.creadas`.
3. Marca la fila como `PUBLICADO` (con `published_at`).

### Idempotencia
- `ms-asignacion`, `ms-finalizacion`, `ms-estado` mantienen cada uno su propia tabla `processed_events_asignacion` / `processed_events_finalizacion` / `processed_events_estado` (event_id PK). Comparten la BD `puntoya_ventas`, por lo que una tabla comun provocaba que un servicio descartara como duplicado un evento ya registrado por otro.
- Si el `eventId` ya fue procesado, el mensaje se ignora.

### DLQ
- Los listeners usan un `DefaultErrorHandler` que reintenta brevemente y luego envía el registro fallido a `ventas.dlq`.

## Ejemplo rápido (curl)

```bash
# Login
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123","role":"ADMIN"}' | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')

# Crear venta (vía BFF)
curl -X POST http://localhost:8080/api/ventas \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"productoId":1,"tiendaId":1,"cantidad":2,"monto":19990}'

# Consultar estado
curl http://localhost:8080/api/estado -H "Authorization: Bearer $TOKEN"
```

Para probar cancelación, enviar `"cancelada": true` en `POST /api/ventas` (el evento llevará el flag y `ms-finalizacion` emitirá `ventas.canceladas`).

## Dockerfiles

Cada módulo tiene un `Dockerfile` que copia el JAR desde `target/*.jar`.

Build (desde `puntoya/services`):
```bash
mvn clean package -DskipTests
docker build -t puntoya/bff:local ./bff
docker build -t puntoya/ms-usuarios:local ./ms-usuarios
# ... etc
```

Los Dockerfiles asumen que el JAR ya fue construido (patrón simple para el laboratorio/Swarm).
En Swarm, las imágenes se etiquetan/pushean como `10.0.1.10:5000/puntoya/<servicio>:latest` según la guía del proyecto.
