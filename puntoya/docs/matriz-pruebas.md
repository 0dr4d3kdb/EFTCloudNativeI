# Matriz de pruebas (PuntoYa)

| Caso | Escenario | Comando / acción | Resultado esperado | Evidencia |
|---|---|---|---|---|
| IaC | Crear infra costo | `terraform apply -var-file=lab.tfvars` | 4 EC2 running, SSM Online | `terraform output`, `aws ssm describe-instance-information` |
| Swarm | Bootstrap cluster | `docker swarm init` + join worker | 1 manager Leader + 1 worker Ready | `docker node ls` |
| Kafka-up | 2 brokers + ZK | compose en kafka-1/kafka-2 | `kafka1`, `kafka2`, `zookeeper` Up | `docker ps` |
| Topics | 5 tópicos RF=2 | `kafka-topics --create ... --replication-factor 2` | ISR completa en los 5 tópicos | `kafka-topics --describe` |
| Broker-down | Caída de broker | `docker stop kafka2` / `docker start kafka2` | ISR baja y recupera;Topics siguen disponibles | capturas antes/durante/después |
| Auth-rol | Login por rol (JWT local) | UI: seleccionar rol y entrar | Token JWT; navegación restringida | captura UI + response `/api/auth/login` |
| CRUD | Usuarios/tiendas/productos | UI Usuarios/Productos | Alta/edición/consulta | capturas UI + API |
| Venta-happy | Crear venta | UI Ventas -> Guardar | Venta creada y outbox PENDIENTE->PUBLICADO | API + tabla outbox |
| Asignación | Consumer asigna | evento `ventas.creadas` | `ventas.asignadas` + estado ASIGNADO | Kafka UI + `/api/estado` |
| Finalización | Consumer finaliza | evento `ventas.asignadas` | `ventas.finalizadas` o `canceladas` | Kafka UI + `/api/estado` |
| DLQ | Evento inválido | publicar payload malo | mensaje en `ventas.dlq` | Kafka UI + log consumer |
| Duplicado | Repetir `eventId` | reenviar evento | `processed_events` evita doble efecto | consulta tabla |
| Swarm-stack | Despliegue app | `docker stack deploy -c stack.yml puntoya` | servicios running en manager | `docker service ls`, `docker stack ps` |
| Frontend | Acceso UI | port-forward 4200 | Login y pantallas por rol | captura navegador |
| Cleanup | Control de costo | `terraform destroy` + borrar S3 | sin recursos cobrando | AWS console |

> Nota EFT: se usa **JWT local** por falta de acceso a Entra ID y **API Gateway no se despliega** en modo costo. Ambos puntos se declaran como desviación justificada en el informe.
