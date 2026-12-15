# Pendientes EFT PuntoYa (DSY1107) — indicador interno

> Documento interno de seguimiento (no fuente de verdad).  
> Repo: https://github.com/0dr4d3kdb/EFTCloudNativeI.git  
> Actualizado: 2026-12-15

## Tareas a realizar ahora (Entregables)

### 1) Saneo y base del repo (sin secretos reales)
- [ ] Revisar/eliminar secretos reales en repo; dejar solo placeholders (`.env.example`, notas "lab only").
- [ ] Verificar con búsqueda (`git grep`) que no queden claves/tokens/credenciales reales.

### 2) Documentación técnica
- [ ] Actualizar `puntoya/README.md` (reproducible: prereqs, build, deploy local/Swarm, smoke tests, troubleshooting, gaps conocidos).
- [ ] Crear diagrama de arquitectura actualizado (`puntoya/docs/arquitectura.md`, Mermaid) con flujo real y desviaciones.
- [ ] Crear ADR breve (`puntoya/docs/adr-001-separacion-ms-validador-negocio.md`) justificando separación `ms-ventas-operaciones` (validador/ingesta+outbox) vs `ms-asignacion`/`ms-finalizacion` (negocio).

### 3) Contrato de eventos y estados
- [ ] Crear `puntoya/docs/contrato-eventos.md`: versionado, `eventId/eventType/occurredAt/sourceEventId`, esquemas y ejemplos por topic (`ventas.creadas/asignadas/finalizadas/canceladas/dlq`).
- [ ] Documentar estados reales y tabla de transición equivalente `PENDING -> PROCESSED/REJECTED` (mapeo a CREADA/ASIGNADA/FINALIZADA + outbox PENDIENTE/PUBLICADO + DLQ), con reglas de idempotencia.

### 4) Pruebas automatizadas mínimas + evidencia
- [ ] Agregar tests (JUnit/Mockito): regla de asignación, idempotencia (mismo `eventId`), DLQ/error de procesamiento, persistencia/outbox, y 1 caso temporal.
- [ ] Ejecutar `mvn -B test` en `puntoya/services` y guardar evidencia en `puntoya/docs/evidencia/`.

### 5) Evidencia runtime (AWS)
- [ ] Auth válida/inválida (JWT propio) contra BFF (`/api/auth/login`, acceso con token inválido/rol incorrecto).
- [ ] Flujo de compra E2E: `POST /api/ventas` -> outbox publicado -> topics -> `GET /api/estado` (FINALIZADA).
- [ ] Evidencia de lista filtrada / criterio de estado mostrado.
- [ ] Kafka: lag consumer groups (ms-asignacion/finalizacion/estado) e ISR/topics describe.
- [ ] Swarm: `node ls`, `service ls/ps`, escala y recuperación (evidencia).
- [ ] Capturas/salidas AWS: route tables, SG, subnets/AZ, SSM, DNS.

### 6) Cierre
- [ ] Actualizar `puntoya/docs/matriz-pruebas.md` con PASS/FAIL/PARCIAL + referencia a evidencias.
- [ ] Checklist final: repo sin secretos reales, build/test ok, demo E2E reproducible.

## Notas
- No commitear/pushear salvo pedido explícito del usuario.
- Gaps conocidos (aceptados por ahora): sin Entra/PKCE/API GW (JWT propio), 1 broker Kafka activo (kafka1 detenido), sin ALB/subredes privadas/DB aislada, SSM manager intermitente.
