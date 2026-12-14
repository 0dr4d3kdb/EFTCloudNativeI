# Pendientes EFT PuntoYa (DSY1107)

Estado base: infra AWS aplicada (modo costo), Kafka 2 brokers + tópicos RF=2 OK, Swarm manager+worker OK, backend Spring Boot compilado, frontend React compilado, stack desplegado (1/1).  
Repo: https://github.com/0dr4d3kdb/EFTCloudNativeI.git

## Auditoría de costos (revisada 2026-12-14, us-east-1, cuenta 471112734651)

### Recursos que generaban costo (antes del apagado)
| Recurso | ID / Detalle | Estado observado | Costo |
|---|---|---:|---|
| EC2 | `puntoya-kafka-1` (`i-0c4b19085f47a554d`, t3.small) | running | Sí (cómputo) |
| EC2 | `puntoya-kafka-2` (`i-06dc35efe3a381fa9`, t3.small) | running | Sí (cómputo) |
| EC2 | `puntoya-swarm-manager-1` (`i-05fc8243dd7c33a0c`, t3.small) | running | Sí (cómputo) |
| EC2 | `puntoya-swarm-worker-1` (`i-0cc73fd5733331b43`, t3.small) | running | Sí (cómputo) |
| EBS gp3 | 4 volúmenes (20+25+20+25 = 90 GB, in-use) | in-use | Sí (almacenamiento, persiste aunque EC2 esté detenida) |
| S3 | `puntoya-artifacts-471112734651` (~artefactos imágenes/stack) | existente | Mínimo (storage) |

### Recursos verificados SIN costo / no presentes
- NAT Gateways: **0**
- ALB/NLB: **0**
- RDS instances: **0** (sin snapshots RDS)
- Elastic IPs asignadas: **0**
- VPC Endpoints: **0**
- Snapshots EBS propios: **0**

### Acción aplicada (sin destruir infraestructura)
- [x] Se **detuvieron (stop)** las 4 instancias EC2 para cortar costo de cómputo (infra Terraform se conserva).
- [ ] **EBS (90 GB gp3)** sigue existiendo y genera costo de almacenamiento menor mientras las instancias estén detenidas (no se puede "apagar" sin destruir). Para costo ~0 total: `terraform destroy` cuando ya no se necesite.
- [ ] **S3** `puntoya-artifacts-471112734651` sigue existiendo (costo mínimo). Eliminarlo cuando no se necesite: `aws s3 rm s3://puntoya-artifacts-471112734651 --recursive && aws s3api delete-bucket --bucket puntoya-artifacts-471112734651 --region us-east-1`.

### Para reanudar el trabajo
1. Encender instancias: `aws ec2 start-instances --region us-east-1 --instance-ids i-0c4b19085f47a554d i-06dc35efe3a381fa9 i-05fc8243dd7c33a0c i-0cc73fd5733331b43`
2. Esperar SSM Online y (si cambian IPs públicas) revisar; las IPs privadas se mantienen en VPC.
3. Levantar Docker/Kafka/Swarm services si no quedaron activos (los contenedores en EC2 Kafka/Swarm pueden requerir `docker start`/`docker compose up -d` o `docker stack deploy` según estado). Verificar con SSM.
4. Al terminar: volver a detener las 4 EC2.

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
- [x] Detener EC2 para cortar costo de cómputo (hecho, sin destruir infra).
- [ ] `terraform destroy -var-file=lab.tfvars` al terminar el proyecto (elimina EBS/VPC/SG/IGW/EC2).
- [ ] Eliminar bucket S3 de artefactos (`puntoya-artifacts-471112734651`) cuando no se use.
- [ ] Verificar en consola: 0 EC2 running, 0 RDS, 0 NAT/ALB/EIP/volúmenes huérfanos.
