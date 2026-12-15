# Pendientes EFT PuntoYa (DSY1107) — indicador interno

> Documento interno de seguimiento (no fuente de verdad).  
> Repo: https://github.com/0dr4d3kdb/EFTCloudNativeI.git  
> Actualizado: 2026-12-15

## Tareas pendientes (restantes)

### Evidencia / documentación
- [ ] Capturar evidencia en vivo fresca de auth inválida (401) en archivo separado dentro de `puntoya/docs/evidencia/`.
- [ ] Agregar evidencia explícita de resolución DNS (VPC DNS habilitado / nota de no zona DNS propia) en `puntoya/docs/evidencia/`.
- [ ] Documentar/ajustar “lista filtrada solo PROCESSED” (hoy se documenta equivalencia; falta filtro explícito en código o justificarlo en matriz).

### Pruebas
- [ ] Ampliar suite mínima: cubrir caso temporal de negocio real (ventana/gracia/eventTime) y/o test Kafka integrado (EmbeddedKafka) para DLQ E2E.

### Swarm / resiliencia
- [ ] Evidenciar escala/recuperación Swarm (scale de servicio + recuperación) y, si aplica, incorporación de 3er worker (no automático hoy).

### Cierre (cuando corresponda)
- [ ] Revisar consistencia final de enlaces/rutas en README raíz y docs.
- [ ] Detener EC2 al terminar demo (corte de cómputo; EBS/S3 siguen con costo menor).

## Notas
- Gaps conocidos (aceptados por ahora): sin Entra/PKCE/API GW (JWT propio), 1 broker Kafka activo (kafka1 detenido), sin ALB/subredes privadas/DB aislada, SSM manager intermitente.
- No commitear/pushear salvo pedido explícito del usuario.
