# Contrato de eventos — PuntoYa (v1)

## Convenciones
- **Formato:** JSON (UTF-8).
- **Versionado:** `eventVersion` recomendado = `1` (si se omite, se asume v1). Cambios backward-compatible: solo agregar campos opcionales. Cambios incompatibles: subir versión.
- **Identidad/idempotencia:** `eventId` (UUID) único por evento. Consumidores deben procesar una sola vez por `eventId` (`processed_events_<servicio>` / `tryMarkProcessed`; una tabla por consumidor).
- **Trazabilidad:** `sourceEventId` = `eventId` del evento que originó la acción.
- **Clave de partición Kafka:** `ventaId` (string). Mantiene orden por venta dentro de una partición.
- **Timestamp:** `occurredAt` (ISO-8601) recomendado; si falta, se usa hora de procesamiento (limitación actual).

## Topics

| Topic | Productor | Consumidores | eventType |
|---|---|---|---|
| `ventas.creadas` | `ms-ventas-operaciones` | `ms-asignacion`, `ms-estado` | `VENTA_CREADA` |
| `ventas.asignadas` | `ms-asignacion` | `ms-finalizacion`, `ms-estado` | `VENTA_ASIGNADA` |
| `ventas.finalizadas` | `ms-finalizacion` | `ms-estado` | `VENTA_FINALIZADA` |
| `ventas.canceladas` | `ms-finalizacion` | `ms-estado` | `VENTA_CANCELADA` |
| `ventas.dlq` | (DeadLetterPublishingRecoverer) | operación/manual | payload original + headers de error |

## Esquemas (v1)

### VENTA_CREADA (`ventas.creadas`)
```json
{
  "eventId": "uuid",
  "eventType": "VENTA_CREADA",
  "ventaId": 123,
  "productoId": 1,
  "tiendaId": 1,
  "cantidad": 2,
  "monto": 99980.0,
  "cancelada": false,
  "estado": "CREADA",
  "occurredAt": "2026-12-15T03:16:53Z"
}
```
Campos mínimos requeridos: `eventId`, `eventType`, `ventaId`, `estado`. Recomendados: `productoId`, `tiendaId`, `cantidad`, `monto`, `cancelada`, `occurredAt`.

### VENTA_ASIGNADA (`ventas.asignadas`)
```json
{
  "eventId": "uuid-nuevo",
  "eventType": "VENTA_ASIGNADA",
  "sourceEventId": "uuid-original",
  "ventaId": 123,
  "areaAsignada": "BODEGA|TIENDA",
  "estado": "ASIGNADA",
  "cancelada": false,
  "productoId": 1, "tiendaId": 1, "cantidad": 2, "monto": 99980.0
}
```
Regla de negocio (actual): `areaAsignada = (hash(ventaId) % 2 == 0) ? "BODEGA" : "TIENDA"`.

### VENTA_FINALIZADA / VENTA_CANCELADA (`ventas.finalizadas` / `ventas.canceladas`)
```json
{
  "eventId": "uuid-nuevo",
  "eventType": "VENTA_FINALIZADA",
  "sourceEventId": "uuid-asignada",
  "ventaId": 123,
  "estado": "FINALIZADA",
  "cancelada": false,
  "areaAsignada": "BODEGA",
  "productoId": 1, "tiendaId": 1, "cantidad": 2, "monto": 99980.0
}
```
Regla: `cancelada=true => estado=CANCELADA, topic ventas.canceladas`; si no, `FINALIZADA` en `ventas.finalizadas`.

### Ejemplo real observado (estado proyectado)
```json
{"eventId":"55461f5b-cc17-47e7-a45c-6668c50a1733","eventType":"VENTA_FINALIZADA","sourceEventId":"59197c73-1c4d-4c70-9b57-4968b9a3c2d4","ventaId":3,"estado":"FINALIZADA","cancelada":false,"areaAsignada":"TIENDA","productoId":1,"tiendaId":1,"cantidad":1,"monto":49990.0}
```

## Estados y transición

### Estados reales (implementación)
- Venta (dominio): `CREADA` -> `ASIGNADA` -> `FINALIZADA` (o `CANCELADA` si `cancelada=true`).
- Outbox (`ms-ventas-operaciones`): `PENDIENTE` -> `PUBLICADO` (con reintento en fallos).
- Proyección (`ms-estado.venta_estado`): último estado por `ventaId` (upsert, idempotente por `eventId`).

### Equivalencia solicitada por pauta (PENDING → PROCESSED/REJECTED)

| Pauta | Estado real | Condición / actor | Efecto |
|---|---|---|---|
| `PENDING` | `CREADA` + outbox `PENDIENTE`/`PUBLICADO` (pendiente de procesar) | Venta creada y persistida; evento emitido | Espera consumo por procesadores |
| `PROCESSED` | `FINALIZADA` (o `ASIGNADA` en curso) proyectada en `venta_estado` | ms-asignacion + ms-finalizacion procesan OK | Estado final disponible para consulta |
| `REJECTED` | Error de validación/procesamiento -> `ventas.dlq` (o rechazo de entrada) | Mensaje inválido / excepción no recuperable | Se preserva evidencia en DLQ; no avanza el flujo normal |

> Nota: el código actual usa los estados de dominio `CREADA/ASIGNADA/FINALIZADA/CANCELADA`; la tabla anterior documenta la equivalencia pedida por la pauta.

## Manejo de errores, DLQ e idempotencia
- **Idempotencia:** consumidores (`ms-asignacion`, `ms-finalizacion`, `ms-estado`) ignoran `eventId` ya procesado.
- **DLQ:** `DefaultErrorHandler` + `DeadLetterPublishingRecoverer` hacia `ventas.dlq` ante error de procesamiento/deserialización.
- **Outbox:** reintento de publicación por scheduler (`publishPending` cada 2s); marca `PUBLICADO` solo tras ACK de Kafka.
- **Reprocesamiento:** reenviar evento con mismo `eventId` no genera duplicado (ignorado); reprocesamiento controlado requiere nuevo `eventId` según caso.
