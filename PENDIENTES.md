# Pendientes EFT PuntoYa (DSY1107)

Estado base: infra AWS aplicada (modo costo), Kafka 2 brokers + tópicos RF=2 OK, Swarm manager+worker OK, backend Spring Boot compilado, frontend React compilado, stack desplegado (1/1).  
Repo: https://github.com/0dr4d3kdb/EFTCloudNativeI.git

## Prioridad alta (cerrar demo funcional)
- [ ] **Aplicar fix de puertos host-mode en manager** (cola SSM quedó atascada tras reboot): ejecutar en SSM del manager `docker stack deploy -c stack.yml puntoya` con el `stack.yml` actualizado (S3) y validar `curl http://localhost:8080/api/health`.
- [ ] **Smoke test E2E por port-forward** (4200/8080): login por cada rol, CRUD usuarios/tiendas/productos, crear venta, ver estado.
- [ ] **Verificar flujo Kafka end-to-end**: venta creada -> outbox PUBLICADO -> `ventas.creadas` -> asignación -> finalización -> estado actualizado (consultar `/api/estado`).
- [ ] **Evidencia caída de broker**: detener `kafka2`, producir/consumir, levantar, mostrar ISR antes/durante/después (capturas).
- [ ] **Evidencia DLQ/idempotencia**: enviar mensaje inválido a tópico y reenviar mismo `eventId`; confirmar `ventas.dlq` y no-duplicado.

## Backend (ajustes)
- [ ] Alinear contrato API con frontend donde falte (ej. ventas: hoy backend recibe `productoId/tiendaId/cantidad/monto/cancelada`; frontend envía eso pero mostrar detalle completo/cliente si se requiere).
- [ ] Agregar endpoints faltantes de CRUD completo (PUT/DELETE) en usuarios/productos/tiendas si la rúbrica lo exige.
- [ ] Endurecer validación JWT por rol en BFF/microservicios (matriz de permisos por endpoint).
- [ ] Agregar tests básicos (JUnit) para auth, outbox y consumidores (idempotencia/DLQ).
- [ ] Manejar configuración Kafka para entorno local (`localhost:9092,localhost:9093`) vs AWS (IPs privadas) por profile.

## Frontend (ajustes)
- [ ] Pulir UX/validaciones (mensajes de error, loading, formulario venta con múltiples items reales si backend lo soporta).
- [ ] Mostrar trazabilidad de eventos/estado por venta (timeline) con datos de `ms-estado`.
- [ ] Ajustar textos para dejar explícito “JWT local (sin Entra ID)” en la pantalla de login/about.

## Infra / DevOps
- [ ] Confirmar/automatizar bootstrap Swarm+Kafka post-`terraform apply` (script SSM o user-data mejorado).
- [ ] Decidir estrategia de imágenes para Swarm multi-nodo (ECR o registry) si se quiere escalar fuera del manager.
- [ ] (Opcional, costo) habilitar RDS/ALB/API Gateway solo para evidencia y destruir después (`target.tfvars`).
- [ ] Revisar SGs: confirmar que no hay inbound público innecesario; documentar tabla de puertos.

## Documentación / entrega EFT
- [ ] Completar `docs/matriz-pruebas.md` con evidencias reales (capturas, IDs, timestamps).
- [ ] Redactar informe de cumplimiento mapeando RF/RNF/rúbrica a evidencia y declarando gaps: **sin Entra ID**, **sin API Gateway en modo costo**, **red pública por costo (sin NAT)**.
- [ ] Incluir diagrama de arquitectura (componentes, redes/SG, flujo Kafka).
- [ ] Preparar guion de demo (5-10 min) y checklist de `terraform destroy` al cierre.

## Limpieza / costos
- [ ] `terraform destroy -var-file=lab.tfvars` al terminar cada sesión.
- [ ] Eliminar bucket S3 de artefactos (`puntoya-artifacts-471112734651`) cuando no se use.
- [ ] Verificar en consola: 0 EC2 running, 0 RDS, 0 NAT/ALB/EIP/volúmenes huérfanos.
