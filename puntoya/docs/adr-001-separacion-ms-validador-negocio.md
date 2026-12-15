# ADR-001 — Separación entre MS validador/ingesta y MS de negocio

- **Estado:** Aceptado (EFT DSY1107 - PuntoYa)
- **Fecha:** 2026-12-15

## Contexto
PuntoYa requiere registrar ventas y procesarlas de forma asíncrona (asignación y finalización) con trazabilidad, tolerancia a fallos y bajo acoplamiento. Se pidió justificar la separación entre un MS validador y un MS de negocio (o alternativa).

## Decisión
Separar en tres roles (equivalencia al “validador vs negocio”):

1. **MS validador/ingesta (transaccional): `ms-ventas-operaciones`**
   - Recibe la solicitud de venta (vía BFF), valida datos mínimos, persiste la venta en PostgreSQL (`ventas`) y registra el evento en **Outbox** (`outbox`, PENDIENTE) en la misma transacción.
   - Publica asíncronamente el evento `VENTA_CREADA` al topic `ventas.creadas` (publisher outbox) y marca el outbox como `PUBLICADO`.
   - Fuente de verdad del registro de la venta.

2. **MS de negocio (procesamiento por etapas): `ms-asignacion` y `ms-finalizacion`**
   - `ms-asignacion`: consume `ventas.creadas`, aplica regla de negocio (asignación de área BODEGA/TIENDA), persiste asignación y publica `VENTA_ASIGNADA` en `ventas.asignadas`.
   - `ms-finalizacion`: consume `ventas.asignadas`, aplica finalización, persiste resultado y publica `VENTA_FINALIZADA` en `ventas.finalizadas`.
   - Cada consumidor es idempotente (control por `eventId` / `processed_events_<servicio>` / `tryMarkProcessed`; una tabla por consumidor).

3. **Proyector de lectura (CQRS ligero): `ms-estado`** (complemento)
   - Consume eventos (`ventas.creadas/asignadas/finalizadas/canceladas`) y mantiene `venta_estado` para consulta; el BFF expone `/api/estado`.

> Nomenclatura: el enunciado menciona “MS validador y MS de negocio”; en esta implementación el validador corresponde a `ms-ventas-operaciones` y el negocio se descompone en `ms-asignacion` + `ms-finalizacion` (dos etapas de negocio).

## Motivación
- **Responsabilidad única:** ingesta/validación/persistencia ≠ reglas de negocio de procesamiento.
- **Consistencia transaccional:** venta + outbox en la misma TX evita perder eventos (patrón Outbox).
- **Desac acoplamiento:** comunicación por eventos Kafka; cada MS escala/despliega independiente.
- **Resiliencia:** reintentos de outbox, consumidores idempotentes, DLQ para mensajes inválidos.
- **Trazabilidad:** `eventId`, `sourceEventId`, estado proyectado.

## Consecuencias / trade-offs
- (+) Menor acoplamiento, mejor recuperación ante fallos, escalado independiente.
- (+) No se pierde evento de venta confirmada (outbox).
- (-) Consistencia eventual entre creación y estado final.
- (-) Mayor complejidad operativa (Kafka, grupos consumidores, monitoreo, orden por partición/key=`ventaId`).
- (-) Requiere disciplina de contrato/versionado de eventos e idempotencia.

## Alternativa considerada
Un solo servicio monolítico “ventas” (validar + asignar + finalizar síncronamente). Se descarta por acoplamiento, menor resiliencia ante fallos parciales y dificultad para escalar/procesar asíncronamente; además no cumple la separación de procesadores exigida por la pauta.
