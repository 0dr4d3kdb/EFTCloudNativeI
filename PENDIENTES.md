# Pendientes EFT PuntoYa (DSY1107) — indicador interno

> Documento interno de seguimiento (no fuente de verdad).  
> Repo: https://github.com/0dr4d3kdb/EFTCloudNativeI.git  
> Actualizado: 2026-12-15

## Tareas pendientes (restantes)

### Evidencia / documentación (mejora opcional)
- [ ] (Opcional) Captura activa DNS (`dig/nslookup`) dentro de VPC; existe evidencia VPC DNS (`puntoya/docs/evidencia/dns-evidencia.txt`).
- [ ] Decisión de alcance: “solo PROCESSED” como filtro en código o equivalencia documentada (hoy documentado en `contrato-eventos.md`/matriz).

### Pruebas (mejora)
- [ ] (Opcional) Caso temporal de negocio (`eventTime`/ventana-gracia) y/o test Kafka integrado (EmbeddedKafka) DLQ E2E. Suite mínima actual pasa (5 tests).

### Cierre
- [ ] Commit/push de cambios locales pendientes (evidencia auth/scale/matriz/pendientes) si el usuario lo pide explícitamente.
- [ ] Cierre definitivo (cuando corresponda): `terraform destroy -var-file=lab.tfvars` y vaciar/eliminar bucket artifacts.

## Estado ya completado
- E2E funcional verificado (venta -> outbox -> Kafka -> asignación/finalización -> estado FINALIZADA).
- DLQ + idempotencia evidenciados.
- Auth inválida/validada capturada en vivo (`puntoya/docs/evidencia/auth-invalid.txt`).
- Swarm scale/recovery evidenciado (`puntoya/docs/evidencia/swarm-scale-recovery.txt`).
- Docs: README (raíz), arquitectura, ADR, contrato eventos, matriz y evidencias.
- Tests mínimos: BUILD SUCCESS (`puntoya/docs/evidencia/tests-2026-12-15.txt`).
- Limpieza repo: eliminados archivos de análisis temporal.
- Manager cambiado a `t3.medium`.

## Notas
- Gaps conocidos (aceptados): JWT propio (sin Entra/PKCE/API GW), 1 broker Kafka activo, sin ALB/subredes privadas/DB aislada, SSM manager intermitente.
- No commitear/pushear salvo pedido explícito del usuario.
