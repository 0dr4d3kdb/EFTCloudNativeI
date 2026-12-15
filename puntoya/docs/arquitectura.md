# Arquitectura — PuntoYa (estado actual)

## Diagrama

```mermaid
flowchart LR
  U[Usuario / Browser] --> FE[Frontend React SPA :4200]
  FE --> BFF[BFF Spring Boot :8080\nJWT propio / proxy]

  BFF --> MUSR[ms-usuarios]
  BFF --> MCAT[ms-catalogo]
  BFF --> MVENT[ms-ventas-operaciones\nvalidación + CRUD + Outbox]
  BFF --> MEST[ms-estado\nproyección lectura]

  MVENT --> DB3[(PostgreSQL db3\nventas/outbox/asignaciones/finalizaciones/venta_estado)]
  MCAT --> DB2[(PostgreSQL db2\ncatálogo)]
  MUSR --> DB1[(PostgreSQL db1\nusuarios)]
  MEST --> DB3
  MASIG[ms-asignacion\nregla negocio] --> DB3
  MFIN[ms-finalizacion\nregla negocio] --> DB3

  MVENT -- VENTA_CREADA\nventas.creadas --> K[(Kafka\nkafka2 :9093)]
  K -- ventas.creadas --> MASIG
  MASIG -- VENTA_ASIGNADA\nventas.asignadas --> K
  K -- ventas.asignadas --> MFIN
  MFIN -- VENTA_FINALIZADA/CANCELADA\nventas.finalizadas/canceladas --> K
  K -- creadas/asignadas/finalizadas/canceladas --> MEST
  K -. error .-> DLQ[ventas.dlq]
```

## Despliegue (AWS lab, modo costo)
- **Swarm:** 1 manager (`10.0.1.157`) + 1 worker (`10.0.2.119`), stack `puntoya` (11 servicios).
- **Kafka:** 2 nodos definidos (`kafka-1 10.0.1.161`, `kafka-2 10.0.2.5`); operación actual con **1 broker activo** (`kafka2:9093`, kafka1 detenido por issue de conectividad) — limitación documentada.
- **DB:** PostgreSQL en contenedores dentro del swarm (db1/db2/db3), no RDS.
- **Acceso admin:** AWS SSM (sin SSH público).
- **Exposición:** BFF publicado en `:8080` del manager; frontend en `:4200`. Sin ALB/API Gateway gestionado en el estado actual.

## Desviaciones conocidas (vs pauta ideal)
- Autenticación: **JWT propio** (sin Entra ID / PKCE / API Gateway authorizer).
- Red: subred pública + SG (modo costo), sin ALB, sin aislamiento privado de DB/Kafka/Swarm, sin evidencia DNS/route tables formal en este doc.
- Kafka: 1 broker activo en operación actual (minISR=1 ajustado para lab).
- Observabilidad/pruebas: limitadas; evidencias manuales.
