# PENDIENTES - PuntoYa (EFT DSY1107)

> Documento interno de seguimiento (no fuente de verdad).  
> Repo: https://github.com/0dr4d3kdb/EFTCloudNativeI.git  
> Actualizado: 2026-12-15 (ALB + Prometheus/Grafana desplegados)

## Tareas pendientes (restantes)

### Observabilidad / ALB (cerrar detalle)
- [x] ALB en Terraform (`enable_alb=true`) activo y targets **healthy**.
  - Frontend: `http://puntoya-alb-1620921442.us-east-1.elb.amazonaws.com/` (TG :4200 healthy)
  - Grafana: `http://puntoya-alb-1620921442.us-east-1.elb.amazonaws.com:3000` (TG :3000 healthy, admin/admin123)
- [x] Micrometer Prometheus + `/actuator/prometheus` en los 7 servicios Spring Boot (compila OK).
- [x] Prometheus + Grafana en `stack.yml` + configs en `puntoya/observability/` desplegados (13/13 servicios 1/1).
- [ ] Revisar **1 target Prometheus en DOWN** (`/targets`) y dejar 7/7 UP.
- [ ] (Opcional) Exponer Prometheus por ALB; hoy solo vía SSM port-forward `:9090`.
- [ ] (Opcional) Loki + Alloy para logs centralizados (rúbrica acepta alternativa equivalente).

### Evidencia / demo
- [ ] Smoke test E2E por ALB (login 4 roles, CRUD usuarios/tiendas/productos, crear venta, ver estado).
- [ ] Verificar flujo Kafka E2E: venta -> outbox -> `ventas.creadas` -> asignación -> finalización -> estado (`/api/estado`).
- [ ] (Opcional) Captura activa DNS (`dig/nslookup`) dentro de VPC; existe evidencia VPC DNS (`puntoya/docs/evidencia/dns-evidencia.txt`).
- [ ] Decisión de alcance: "solo PROCESSED" como filtro en código o equivalencia documentada (hoy en `contrato-eventos.md`/matriz).

### Pruebas (mejora)
- [ ] (Opcional) Caso temporal de negocio (`eventTime`/ventana-gracia) y/o test Kafka integrado (EmbeddedKafka) DLQ E2E. Suite mínima actual pasa (5 tests).

### Cierre
- [ ] Cierre definitivo (cuando corresponda): `terraform destroy -var-file=lab.tfvars` y vaciar/eliminar bucket artifacts.
- [ ] Al terminar demo: detener las 4 EC2 para cortar costo de cómputo (sin destruir infra).

## Estado ya completado
- E2E funcional verificado (venta -> outbox -> Kafka -> asignación/finalización -> estado FINALIZADA).
- DLQ + idempotencia evidenciados.
- Auth inválida/validada capturada en vivo (`puntoya/docs/evidencia/auth-invalid.txt`).
- Swarm scale/recovery evidenciado (`puntoya/docs/evidencia/swarm-scale-recovery.txt`).
- Docs: README (raíz), arquitectura, ADR, contrato eventos, matriz y evidencias.
- Tests mínimos: BUILD SUCCESS (`puntoya/docs/evidencia/tests-2026-12-15.txt`).
- ALB + Prometheus + Grafana desplegados y operativos (Grafana accesible por ALB).
- Manager recreado como `t3.medium` (`i-0ac43114e04763c07`, 10.0.1.242); worker `i-0cc73fd5733331b43`. Kafka1/Kafka2 UP. Stack 13/13.

## Infra actual (costo activo)
- EC2 RUNNING: kafka-1 `i-0c4b19085f47a554d` (10.0.1.161), kafka-2 `i-06dc35efe3a381fa9` (10.0.2.5), manager `i-0ac43114e04763c07` (10.0.1.242, t3.medium), worker `i-0cc73fd5733331b43` (10.0.2.119).
- ALB activo (costo) + 4x EBS gp3 (90GB) + S3 `puntoya-artifacts-471112734651`.
- Sin NAT / RDS / EIP / VPC endpoints.

## Notas
- Gaps conocidos (aceptados): JWT propio (sin Entra/PKCE/API GW), red pública por costo (sin NAT/privadas), SSM manager intermitente con comandos largos.
- 1 target Prometheus en DOWN (revisar).