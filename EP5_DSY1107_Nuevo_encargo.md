**DSY1107 \| DESARROLLO CLOUD NATIVE I** 

**EVALUACIÓN PARCIAL N° 5** 

**Encargo \| Streaming resiliente de ventas** *Integración, validación y recuperación con Kafka Streams* 

**Asignatura** DSY1107 · Desarrollo Cloud Native I 

**Situación evaluativa** Encargo práctico · trabajo en parejas 

**Ponderación** 12% de la asignatura 

**Tiempo de referencia** 5 horas pedagógicas en taller y trabajo personal 

**Entrega** Enlaces a repositorios GitHub enviados por AVA y al correo docente 

**1\. Propósito** 

Construir y justificar un flujo de ventas en tiempo real basado en el laboratorio entregado: Kafka con dos brokers,  Kafka Streams en Java, ventanas por tiempo de evento, agregados por tienda, DLQ y observabilidad. El sistema  debe seguir procesando durante fallos controlados y permitir demostrar con evidencia qué ocurre con mensajes  inválidos, duplicados y tardíos. 

**Cambio de alcance.** Esta versión reemplaza los requisitos de Angular y RabbitMQ. La solución evaluada se  limita al sistema Kafka y sus herramientas de ejecución, administración y monitoreo presentes en el material  del curso. 

**2\. Escenario** 

Una cadena de tiendas recibe ventas en el tópico ventas-raw. Kafka Streams agrupa por tienda en ventanas  tumbling de tiempo de evento y publica un resumen en ventas-agregadas. Los datos defectuosos se conservan en  ventas-raw-dlq para inspección y corrección. Durante una prueba se detiene un broker y luego se reinicia; el  equipo debe explicar ISR, disponibilidad y límites de esta arquitectura. 

**3\. Requisitos del sistema** 

1\. Partir del proyecto del folder y conservar una forma reproducible de levantar Kafka, ZooKeeper, la aplicación y  el monitoreo con los archivos Docker Compose y env de ejemplo. No subir secretos reales. 2\. Documentar el flujo productor → ventas-raw → Kafka Streams → ventas-agregadas y la ruta de rechazo →  ventas-raw-dlq. Usar eventos JSON tipados o DTO equivalentes y claves Kafka justificadas. 3\. Mantener agregación por tienda en ventanas tumbling basadas en eventTime. Definir y justificar duración y  período de gracia. Publicar campos que permitan interpretar inicio/fin de ventana, conteo, monto y ticket  promedio. 

4\. Validar JSON, eventTime y reglas de negocio. Ante un evento inválido, continuar procesando el flujo, registrar  un log contextual y escribir en DLQ el valor original, la clave, el tópico fuente y el motivo.

EP5 · Encargo • 1   
**DSY1107 \| DESARROLLO CLOUD NATIVE I** 

5\. Implementar detección de duplicados de negocio usando eventId y estado Kafka Streams. Explicar por qué  exactly\_once\_v2 evita duplicados de procesamiento/transacción, pero no identifica por sí solo dos eventos de  negocio repetidos enviados por el productor. 

6\. Agregar un generador o mecanismo reproducible de prueba que permita emitir eventos válidos y casos  controlados: JSON malformado; campo obligatorio ausente o inválido; total que no coincide con cantidad ×  precio; eventId repetido; y evento con eventTime anterior al evento más reciente. 

7\. Definir qué ocurre con eventos tardíos dentro del período de gracia y con los que llegan después. Probar el  comportamiento elegido y documentar cómo se detectan los descartes; no clasificar automáticamente un  evento tardío como JSON inválido. 

8\. Crear scripts o instrucciones repetibles para crear e inspeccionar los tópicos y consumer groups, incluyendo  particiones, factor de replicación, retención y configuración relevante. En el clúster base de dos brokers no  configurar RF=3; justificar la distribución seleccionada. 

9\. Ejecutar una prueba de detención de un broker: mostrar ISR antes/durante/después, confirmar el  comportamiento de producción y consumo, reiniciar el broker y describir cualquier atraso o restauración de  estado. 

10\. Incluir pruebas automatizadas para validación, DLQ, duplicados, agregación y al menos un escenario  temporal. Las pruebas deben poder ejecutarse desde el repositorio y su resultado debe quedar documentado. 11\. Entregar un README con arquitectura, prerrequisitos, comandos exactos, variables configurables,  escenarios de prueba, resultados esperados, límites conocidos y pasos de recuperación. 

**4\. Escenarios mínimos de demostración** 

Caso Problema que se inyecta Evidencia de solución 

Mensaje inválido JSON o campos de venta no válidos El consumidor sigue activo; DLQ contiene original y causa;  log correlacionable. 

Duplicado Mismo eventId enviado más de una vez Conteo/monto no se duplican; offsets y estado permiten  explicar la decisión. 

Tardío eventTime fuera de orden, dentro y fuera  de gracia   
Resultado observado según política; se distingue dato  inválido de evento tardío. 

Broker detenido Detener broker 2 durante producción ISR degradado y luego recuperado; explicación de  min.insync.replicas y RF. 

consumidor Reiniciar Kafka Streams Restauración/continuidad desde offsets y changelog; no    
Reinicio del  

hay pérdida silenciosa. 

**5\. Entregables** 

• Informe o Manual de ejecución y matriz de escenarios con comandos, resultado esperado y evidencia  obtenida. 

• Diagrama actualizado que refleje componentes, tópicos, claves, particiones, replicación y flujo de DLQ. • Evidencias de ejecución: resultados de pruebas, mensajes representativos de entrada/salida/DLQ y capturas o  salidas CLI de topics, ISR y consumer lag. 

• No incluir archivos .env con credenciales, contraseñas, tokens ni datos personales.

EP5 · Encargo • 2   
**DSY1107 \| DESARROLLO CLOUD NATIVE I** 

**6\. Criterios de aceptación** 

• El proyecto compila y puede levantarse siguiendo el README sin editar código para cada prueba. • Los errores de entrada no detienen el consumidor ni desaparecen sin rastro. 

• La política de duplicados y la semántica de tiempo están implementadas y explicadas con casos reproducibles. • La tolerancia demostrada se corresponde con dos brokers y RF configurado; se explicita que ZooKeeper en un  solo nodo sigue siendo un punto único de falla. 

• La evidencia permite a otra persona repetir las pruebas y comparar el resultado con lo esperado. **Pauta de evaluación**   
Cada indicador se califica en uno de cinco niveles. El puntaje del indicador corresponde al porcentaje de su  ponderación: 100%, 80%, 60%, 30% o 0%. 

**1\. Cliente Kafka, tópicos y configuración reproducible — 15%** 

**100%:** Bootstrap, serializers, grupos, particiones, réplicas, retención y configuración avanzada están centralizados,  justificados y se levantan sin ajustes manuales. 

**80%:** Configuración funcional con una omisión menor. 

**60%:** Flujo básico funciona, pero parámetros están incompletos o dispersos. 

**30%:** Configuración inestable o no reproducible. 

**0%:** No existe conexión Kafka funcional. 

**2\. Productor, consumidor y diseño de eventos — 15%** 

**100%:** Eventos coherentes y tipados, clave justificada, productor y consumidor operan en el flujo definido. **80%:** Flujo completo con detalles menores de estructura o validación. 

**60%:** Solo parte del flujo o DTO inconsistente. 

**30%:** Productor/consumidor apenas operativo. 

**0%:** No hay flujo funcional. 

**3\. Ventanas, agregación y tiempo de evento — 15%** 

**100%:** Agregados correctos por tienda, eventTime, ventanas y gracia demostrados con casos normales y tardíos. **80%:** Agregación correcta con limitación menor explicada. 

**60%:** Agregación básica con semántica temporal parcial. 

**30%:** Resultados inconsistentes o basados solo en hora de llegada. 

**0%:** No hay agregación funcional. 

**4\. Validación, logs y DLQ — 15%** 

**100%:** Errores de sintaxis y negocio se aíslan; DLQ preserva original, clave y causa; logs son útiles y el flujo  continúa. 

**80%:** DLQ funcional con falta menor de contexto. 

**60%:** Errores básicos registrados, pero cobertura parcial. 

**30%:** Errores interrumpen el flujo o se pierden. 

**0%:** No existe manejo de errores.

EP5 · Encargo • 3   
**DSY1107 \| DESARROLLO CLOUD NATIVE I** 

**5\. Duplicados y semántica de entrega — 15%** 

**100%:** Deduplicación por eventId con estado y ventana de retención justificados; distingue idempotencia/EOS de  duplicados de negocio. 

**80%:** Deduplicación funcional con un límite menor. 

**60%:** Detecta el caso pero no cubre recuperación o persistencia. 

**30%:** Confunde exactly-once con deduplicación o permite doble conteo. 

**0%:** No contempla duplicados. 

**6\. Recuperación y observabilidad operativa — 10%** 

**100%:** Demuestra caída/reinicio, ISR, lag, restauración de estado y límites del diseño con evidencia. **80%:** Prueba de fallo correcta con explicación incompleta de una métrica. 

**60%:** Muestra disponibilidad básica sin evidenciar recuperación completa. 

**30%:** Prueba parcial o sin medidas observables. 

**0%:** No hay escenario de recuperación. 

**7\. Pruebas, documentación y entrega — 15%** 

**100%:** Pruebas automatizadas cubren requisitos clave; README permite reproducir; repositorio limpio de secretos. **80%:** Entrega reproducible con cobertura o documentación menor pendiente. 

**60%:** Pruebas/documentación básicas, requieren asistencia. 

**30%:** Evidencia insuficiente o repositorio difícil de ejecutar. 

**0%:** No se puede revisar o ejecutar el entregable. 

**Total: 100%** 

**7\. Niveles de logro** 

Muy buen desempeño: 100% del indicador. Buen desempeño: 80%. Desempeño aceptable: 60%. Desempeño  incipiente: 30%. Desempeño no logrado: 0%. El equipo debe poder explicar las decisiones y reproducir los  escenarios presentados.

EP5 · Encargo • 4 