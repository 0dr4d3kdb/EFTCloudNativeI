# Matriz de pruebas — PuntoYa (EFT DSY1107)

> Evidencia recopilada en lab AWS (2026-12-15). Archivos en `puntoya/docs/evidencia/`.  
> Nota: ejecución manual guiada (no suite automatizada completa).

## Resumen

| ID | Caso | Resultado | Evidencia |
|---|---|---:|---|
| P1 | Login JWT válido | PASS | BFF `/api/auth/login` retorna token (usuario `ventas`) |
| P2 | Auth inválida (sin/credencial mala/token inválido) | PASS | 401 con token inválido en `/api/estado` (`HTTP 401`), 401 con credenciales inválidas en `/api/auth/login` (ver `evidencia/auth-invalid.txt`) |
| P3 | Crear venta (CRUD + outbox) | PASS | `POST /api/ventas` -> 201; outbox `PENDIENTE`->`PUBLICADO` |
| P4 | Flujo E2E venta -> estado FINALIZADA | PASS | ventaId 2 y 3 FINALIZADA (BODEGA/TIENDA) en `venta_estado` y `GET /api/estado` |
| P5 | Idempotencia (mismo `eventId`) | PASS | Reenvío `eventId=3a1c0e1a-8758-4617-9083-0c459b6684d4` a `ventas.creadas`; `ventas.asignadas/finalizadas` sin incremento de offset (sin propagación duplicada) |
| P6 | Mensaje inválido -> DLQ | PASS | Mensaje no-JSON publicado a `ventas.creadas`; `ventas.dlq` offset incrementó (2 msgs) y payload visible en DLQ |
| P7 | Consumer lag Kafka | PASS | `ms-asignacion/ms-finalizacion/ms-estado` lag 0 (partición 2, offsets 2) |
| P8 | Swarm servicios operativos | PASS | `docker service ls`: 11/11 servicios `1/1` |
| P9 | Escala/recuperación Swarm | PASS (parcial) | 2 nodos estables; scale/recovery de servicio BFF evidenciado (convergencia a 1/1) en `evidencia/swarm-scale-recovery.txt`. Sin 3er worker automático. |
| P10 | Red/SSM/seguridad (capturas AWS) | PASS (parcial DNS) | `evidencia/aws-network-ssm.txt` (subnets/AZ, route tables, SG, SSM, VPC DNS). Resolución DNS: VPC `EnableDnsSupport/DnsHostnames=true` (sin zona DNS propia). |
| P11 | Pruebas automatizadas (mvn test) | PASS (mínima) | `evidencia/tests-2026-12-15.txt` (`BUILD SUCCESS`, 5 tests: regla/idempotencia/error DLQ/outbox+temporal/validación) |

## Detalle de evidencia clave

### P3/P4 — E2E (confirmado)
- Outbox (DB `puntoya_ventas`):
  - id=1 event_id=`3a1c0e1a-8758-4617-9083-0c459b6684d4` status=`PUBLICADO` published_at=`2026-12-15 03:16:53.339422`
  - id=2 event_id=`3096a469-9f65-4c1d-a8b5-03f09c59456b` status=`PUBLICADO` published_at=`2026-12-15 03:16:53.454776`
- Asignaciones:
  - venta_id=2 area=BODEGA event_id=`3a1c0e1a-8758-4617-9083-0c459b6684d4`
  - venta_id=3 area=TIENDA event_id=`3096a469-9f65-4c1d-a8b5-03f09c59456b`
- Finalizaciones:
  - venta_id=2 FINALIZADA event_id=`50f54715-d3ea-4163-9205-b159fb641f31`
  - venta_id=3 FINALIZADA event_id=`59197c73-1c4d-4c70-9b57-4968b9a3c2d4`
- `venta_estado` / `GET /api/estado`:
  - ventaId=2 estado=FINALIZADA area=BODEGA last_event_id=`6c4fcafc-ee1f-46ad-8ea8-6dfba9132780` updated_at=`2026-12-15 04:09:29.834555`
  - ventaId=3 estado=FINALIZADA area=TIENDA last_event_id=`55461f5b-cc17-47e7-a45c-6668c50a1733` updated_at=`2026-12-15 04:09:29.841333`

### P5 — Idempotencia
- Se re-publicó el mismo evento (`eventId=3a1c0e1a-8758-4617-9083-0c459b6684d4`, ventaId=2) en `ventas.creadas`.
- Resultado: `ventas.asignadas` y `ventas.finalizadas` permanecieron en offset 2 (sin nuevos eventos). No hubo propagación duplicada.

### P6 — DLQ
- Se publicó payload inválido `THIS_IS_NOT_JSON_*` en `ventas.creadas`.
- `ventas.dlq` offset total incrementó a 2 (2 mensajes, uno por grupo consumidor afectado). Payload observado en DLQ: `THIS_IS_NOT_JSON_1797307938`.

### P7 — Lag/consumo
- `kafka-consumer-groups --describe`: `ms-asignacion`, `ms-finalizacion`, `ms-estado` con `LAG=0` en particiones consumidas.
- Offsets observados: `ventas.creadas/asignadas/finalizadas` partición 2 = 2.

### P8 — Swarm
- 11/11 servicios `1/1` (bff, frontend, ms-usuarios, ms-catalogo, ms-ventas-operaciones, ms-asignacion, ms-finalizacion, ms-estado, postgres-db1/2/3).
- Manager `ip-10-0-1-157` (Leader) + worker `ip-10-0-2-119` (Ready).

## Limitaciones / notas
- Operación Kafka en lab con **1 broker activo** (`kafka2:9093`, kafka1 detenido por conectividad). minISR=1 para lab. ISR/2-broker no evidenciado en operación simultánea.
- Sin Entra ID/PKCE/API Gateway (JWT propio).
- Sin ALB/subredes privadas/DB aislada/DNS formal en esta evidencia.
- Pruebas automatizadas y capturas AWS de red pendientes (ver tareas en `PENDIENTES.md`).


