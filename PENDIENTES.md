# Pendientes EFT PuntoYa (DSY1107) — indicador interno

> Documento interno de seguimiento (no fuente de verdad).  
> Repo: https://github.com/0dr4d3kdb/EFTCloudNativeI.git

## Estado actual (2026-12-15)
- Infra AWS (us-east-1, cuenta 471112734651) **encendida**: 4 EC2 running (kafka-1 `10.0.1.161`, kafka-2 `10.0.2.5`, swarm-manager `10.0.1.157`, swarm-worker `10.0.2.119`), SSM Online.
- Swarm OK (manager+worker). Stack `puntoya` **11/11 servicios 1/1**.
- BFF/health/login OK. Frontend `:4200` OK.
- Fix aplicado y desplegado: `POST /api/ventas` ya responde 201 (se corrigió `VentaRepository.insertVenta` para Postgres: `new String[]{"id"}` en vez de `RETURN_GENERATED_KEYS`).
- Fix aplicado: `ms-estado` con `JWT_SECRET` en stack (antes 401 por secret por defecto); `/api/estado` responde 200.
- Kafka brokers levantados (zookeeper+kafka1+kafka2 en ejecución). Topics RF=2/ISR OK.

## Prioridades actuales (orden)
1. **[BLOQUEANTE] Destrabar publicación Kafka / flujo E2E**
   - Síntoma: ventas se crean y quedan en `outbox` `PENDIENTE`; no se publican a Kafka, por eso `/api/estado` sale vacío.
   - Causa: desde contenedores Swarm en el manager no hay conectividad TCP a `10.0.1.161:9092` (kafka1, misma subnet) pero sí a `10.0.2.5:9093` (kafka2). Producer falla por timeout/metadata.
   - Acción: aplicar fix de red/config (opción rápida lab: usar 1 broker alcanzable o ajustar advertised.listeners/proxy/ruta) y reiniciar `ms-ventas-operaciones` para vaciar outbox.

2. **Validar flujo E2E completo**
   - `POST /api/ventas` -> outbox PUBLICADO -> `ventas.creadas` -> asignación/finalización -> `ms-estado` proyecta -> `GET /api/estado` muestra la venta.

3. **Punto 6 rúbrica >= 60% (evidencia mínima)**
   - Caso inválido -> `ventas.dlq` (evidencia).
   - Reenvío mismo `eventId` -> sin duplicado (idempotencia).
   - Nota de reintento/outbox.

4. **Evidencia broker/ISR**
   - Caída de un broker + recuperación + evidencia ISR/consumo (puede combinarse con prioridad 1/2).

5. **Docs/evidencias**
   - Actualizar `puntoya/docs/matriz-pruebas.md` con evidencia real (IDs/timestamps/capturas).
   - Declarar gaps aceptados: sin Entra ID (JWT propio), sin API Gateway gestionado, modo costo (subred pública + SG + SSM), observabilidad limitada.

6. **Próxima iteración (no ahora)**
   - **ALB** (prioridad) + subredes privadas, DB aislada, route tables/DNS (punto 2).
   - 3er worker auto-join (punto 7).
   - Hardening JWT/roles, CRUD completo, tests.

7. **Costos / cierre**
   - Al terminar: detener las 4 EC2 (corta cómputo). Recordar que EBS/S3 siguen generando costo menor.
   - Cierre definitivo: `terraform destroy -var-file=lab.tfvars` y eliminar bucket `s3://puntoya-artifacts-471112734651`.

## Notas operativas
- Despliegue manager: `cd /opt/puntoya/deploy` + `docker stack deploy -c stack.yml puntoya` (ver README).
- SSM del manager se atascó varias veces (`Pending/Delayed`); recuperar con stop/start de la instancia y usar comandos SSM cortos.
- No commitear/pushear salvo pedido explícito del usuario.
