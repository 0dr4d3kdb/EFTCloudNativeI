Laboratorio act\_2: ventas en tiempo real con Kafka (2  brokers \+ Kafka Streams en Java) 

Basado en 3.1.2 Particiones, consumer groups y procesamiento en tiempo real.pdf.  Implementa con Kafka Streams (Java 21\) los conceptos del PDF: particiones, consumer  group, ventana de tiempo, agregación con estado, changelog y exactly-once. 

Propósito 

Montar un flujo de streaming realista de una tienda tipo Paris/Falabella: un producer  genera ventas aleatorias, Kafka las reparte en particiones y un consumer calcula  agregados por tienda en ventanas de tiempo, publicando el resultado en otro topic. 

El laboratorio tiene 4 instancias EC2 que deberas crear, incluida la de monitoreo: 

• kafka-1 (i-xxx): ZooKeeper \+ broker 1 (us-east-1a, 10.10.0.xx). 

• kafka-2 (i-xxx): broker 2 (us-east-1b, 10.10.0.xx). 

• app (i-xxx): producer y consumer en contenedores separados (10.10.0.xx). • monitoring (i-xxx): Prometheus y Grafana (10.10.0.xx). 

• Guías:  

o Despliegue de Prometheus/Grafana 

o Scraping de Kafka, ZooKeeper y la app. 

Parametros de la instancia: 

• OS Ubuntu 

• Arq T3.small (Capa Gratutita) 

Reglas de entrada:

| SG Puerto Origen Motivo |  |  |  |
| :---- | ----- | :---- | :---- |
| **sg-kafka**  | 9092  | 10.10.0.0/22  | brokers entre sí y app |
| **sg-kafka**  | 2181  | 10.10.0.0/22  | broker 2 hacia ZooKeeper de kafka-1 (broker 1 lo usa local) |
| **sg-kafka**  | 8080  | 0.0.0.0/0  | Kafka UI del laboratorio; requiere login |
| **sg-monitoring**  | 3000  | 0.0.0.0/0  | Grafana del laboratorio (HTTP; protege con contraseña y no uses credenciales reutilizadas) |
| **sg-kafka**  | 9404-9405  | sg-monitoring  | métricas JMX de brokers Kafka y ZooKeeper |
| **sg-app**  | 9406-9407  | sg-monitoring  | métricas JMX de producer/Kafka Streams |

Arquitectura 

![][image1]img\_01.png Diagrama de arquitectura a probar 

Paso 1: Levantar kafka-1 (ZooKeeper \+ broker 1\) 

Crear un .env para el broker 1  

nano broker-a.env 

\# EC2 zookeeper: ZooKeeper \+ broker 1 

BROKER\_ID=1 

BROKER\_PRIVATE\_IP=10.10.0.60 \<- IP de la Misma maquina donde se montara ZK\_CONNECT=10.10.0.60:2181 \<- IP de la Misma maquina donde se montara 

KAFKA\_BOOTSTRAP=10.10.0.60:9092,10.10.0.88:9092 \<- IP de la Misma maquina donde  se montara \+ el segundo broker  

KAFKA\_UI\_USERNAME=admin 

KAFKA\_UI\_PASSWORD=admin12345 \<- recomiendo cambiarla para produccion 

Crear docker-compose.broker.yaml con zookeper kafka y kafka-ui 

nano docker-compose.broker.yaml 

name: kafka-broker  
services: 

 zookeeper: 

 profiles: \["zk"\] 

 image: confluentinc/cp-zookeeper:7.6.14 

 container\_name: zookeeper 

 restart: unless-stopped 

 environment: 

 ZOOKEEPER\_CLIENT\_PORT: 2181 

 ZOOKEEPER\_TICK\_TIME: 2000 

 JAVA\_TOOL\_OPTIONS: "-javaagent:/opt/monitoring/jmx/jmx\_prometheus\_javaagent 1.7.0.jar=9405:/opt/monitoring/jmx/config.yml" 

 ports: 

 \- "2181:2181" 

 \- "\${BROKER\_PRIVATE\_IP:?define BROKER\_PRIVATE\_IP en el env-file}:9405:9405"  volumes: 

 \- zookeeper-data:/var/lib/zookeeper/data 

 \- zookeeper-log:/var/lib/zookeeper/log 

 \- /opt/monitoring/jmx:/opt/monitoring/jmx:ro 

 healthcheck: 

 test: \["CMD-SHELL", "env \-u JAVA\_TOOL\_OPTIONS cub zk-ready localhost 2181  \>/dev/null 2\>&1"\] 

 interval: 10s 

 timeout: 5s 

 retries: 10 

 start\_period: 15s  
 kafka: 

 image: confluentinc/cp-kafka:7.6.14 

 container\_name: kafka 

 restart: unless-stopped 

 ports: 

 \- "9092:9092" 

 \- "\${BROKER\_PRIVATE\_IP:?define BROKER\_PRIVATE\_IP en el env-file}:9404:9404"  environment: 

 KAFKA\_BROKER\_ID: \${BROKER\_ID:?define BROKER\_ID en el env-file}  KAFKA\_ZOOKEEPER\_CONNECT: \${ZK\_CONNECT:?define ZK\_CONNECT en el env-file} 

 JAVA\_TOOL\_OPTIONS: "-javaagent:/opt/monitoring/jmx/jmx\_prometheus\_javaagent 1.7.0.jar=9404:/opt/monitoring/jmx/config.yml" 

 KAFKA\_LISTENERS: PLAINTEXT://:9092 

 KAFKA\_ADVERTISED\_LISTENERS: PLAINTEXT://\${BROKER\_PRIVATE\_IP:?define  BROKER\_PRIVATE\_IP en el env-file}:9092 

 KAFKA\_LISTENER\_SECURITY\_PROTOCOL\_MAP: PLAINTEXT:PLAINTEXT  KAFKA\_INTER\_BROKER\_LISTENER\_NAME: PLAINTEXT 

 KAFKA\_LOG\_DIRS: /var/lib/kafka/data 

 KAFKA\_OFFSETS\_TOPIC\_REPLICATION\_FACTOR: 2 

 KAFKA\_TRANSACTION\_STATE\_LOG\_REPLICATION\_FACTOR: 2 

 KAFKA\_TRANSACTION\_STATE\_LOG\_MIN\_ISR: 1 

 KAFKA\_DEFAULT\_REPLICATION\_FACTOR: 2 

 KAFKA\_MIN\_INSYNC\_REPLICAS: 1 

 KAFKA\_GROUP\_INITIAL\_REBALANCE\_DELAY\_MS: 0 

 KAFKA\_AUTO\_CREATE\_TOPICS\_ENABLE: "false" 

 volumes: 

 \- kafka-data:/var/lib/kafka/data  
 \- /opt/monitoring/jmx:/opt/monitoring/jmx:ro 

 healthcheck: 

 test: 

 \- CMD-SHELL 

 \- env \-u JAVA\_TOOL\_OPTIONS kafka-broker-api-versions \--bootstrap-server  localhost:9092 \>/dev/null 2\>&1 

 interval: 10s 

 timeout: 5s 

 retries: 10 

 start\_period: 30s 

 kafka-ui: 

 profiles: \["ui"\] 

 image: provectuslabs/kafka-ui:v0.7.2 

 container\_name: kafka-ui 

 restart: unless-stopped 

 environment: 

 KAFKA\_CLUSTERS\_0\_NAME: ventas-lab 

 KAFKA\_CLUSTERS\_0\_BOOTSTRAPSERVERS: \${KAFKA\_BOOTSTRAP:?define  KAFKA\_BOOTSTRAP en el env-file} 

 KAFKA\_CLUSTERS\_0\_ZOOKEEPER: \${ZK\_CONNECT:?define ZK\_CONNECT en el env file} 

 KAFKA\_CLUSTERS\_0\_READONLY: "true" 

 AUTH\_TYPE: LOGIN\_FORM 

 SPRING\_SECURITY\_USER\_NAME: \${KAFKA\_UI\_USERNAME:?define  KAFKA\_UI\_USERNAME en el env-file}  
 SPRING\_SECURITY\_USER\_PASSWORD: \${KAFKA\_UI\_PASSWORD:?define  KAFKA\_UI\_PASSWORD en el env-file} 

 ports: 

 \- "8080:8080" 

volumes: 

 zookeeper-data: 

 zookeeper-log: 

 kafka-data: 

Levantar el docker-compose 

docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \--profile zk up \-d docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env ps \# verificar el brooker    
\`\`\`bash 

sudo docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env exec \-T kafka kafka-broker-api-versions \--bootstrap-server 10.10.0.60:9092 \| grep 'rack: null' 

\`\`\` 

Interfaz web de Kafka 

El servicio opcional \`kafka-ui\` permite inspeccionar brokers, topics, particiones y  consumer groups de ambos nodos. Sus direcciones se leen de \`KAFKA\_BOOTSTRAP\` y  \`ZK\_CONNECT\` en el env-file, no están duplicadas en Compose. La UI queda en modo de  solo lectura y usa formulario de inicio de sesión. Se configura también con ZooKeeper,  pero no es un explorador general de sus znodes. 

Para usar la UI públicamente, permite TCP \`8080\` en el security group y visita  \`http\://\<DNS-público-de-kafka-1\>:8080\`. El DNS público de EC2 puede cambiar al  detener e iniciar la instancia. La regla de security group para 8080 no debe abrir Kafka  \`9092\` ni ZooKeeper \`2181\` a Internet.  
![][image2]

Paso 2\. Levantar kafka-2 (broker 2\) 

Crear el .env para la instancia de kafka que seria el segundo broker 

\$ nano broker-b.env 

\# EC2 kafka-2: broker 2 (sin ZooKeeper; usa el de kafka-1) 

BROKER\_ID=2 

BROKER\_PRIVATE\_IP=10.10.0.88 

ZK\_CONNECT=10.10.0.60:2181 

KAFKA\_BOOTSTRAP=10.10.0.60:9092,10.10.0.88:9092 

Crear el docker-compose para el segundo broker  

\$ nano docker-compose.broker.yaml 

name: kafka-broker 

services: 

 zookeeper: 

 profiles: \["zk"\] 

 image: confluentinc/cp-zookeeper:7.6.14 

 container\_name: zookeeper 

 restart: unless-stopped  
 environment: 

 ZOOKEEPER\_CLIENT\_PORT: 2181 

 ZOOKEEPER\_TICK\_TIME: 2000 

 JAVA\_TOOL\_OPTIONS: "-javaagent:/opt/monitoring/jmx/jmx\_prometheus\_javaagent 1.7.0.jar=9405:/opt/monitoring/jmx/config.yml" 

 ports: 

 \- "2181:2181" 

 \- "\${BROKER\_PRIVATE\_IP:?define BROKER\_PRIVATE\_IP en el env-file}:9405:9405"  volumes: 

 \- zookeeper-data:/var/lib/zookeeper/data 

 \- zookeeper-log:/var/lib/zookeeper/log 

 \- /opt/monitoring/jmx:/opt/monitoring/jmx:ro 

 healthcheck: 

 test: \["CMD-SHELL", "env \-u JAVA\_TOOL\_OPTIONS cub zk-ready localhost 2181  \>/dev/null 2\>&1"\] 

 interval: 10s 

 timeout: 5s 

 retries: 10 

 start\_period: 15s 

 kafka: 

 image: confluentinc/cp-kafka:7.6.14 

 container\_name: kafka 

 restart: unless-stopped 

 ports: 

 \- "9092:9092" 

 \- "\${BROKER\_PRIVATE\_IP:?define BROKER\_PRIVATE\_IP en el env-file}:9404:9404"  
 environment: 

 KAFKA\_BROKER\_ID: \${BROKER\_ID:?define BROKER\_ID en el env-file}  KAFKA\_ZOOKEEPER\_CONNECT: \${ZK\_CONNECT:?define ZK\_CONNECT en el env-file} 

 JAVA\_TOOL\_OPTIONS: "-javaagent:/opt/monitoring/jmx/jmx\_prometheus\_javaagent 1.7.0.jar=9404:/opt/monitoring/jmx/config.yml" 

 KAFKA\_LISTENERS: PLAINTEXT://:9092 

 KAFKA\_ADVERTISED\_LISTENERS: PLAINTEXT://\${BROKER\_PRIVATE\_IP:?define  BROKER\_PRIVATE\_IP en el env-file}:9092 

 KAFKA\_LISTENER\_SECURITY\_PROTOCOL\_MAP: PLAINTEXT:PLAINTEXT  KAFKA\_INTER\_BROKER\_LISTENER\_NAME: PLAINTEXT 

 KAFKA\_LOG\_DIRS: /var/lib/kafka/data 

 KAFKA\_OFFSETS\_TOPIC\_REPLICATION\_FACTOR: 2 

 KAFKA\_TRANSACTION\_STATE\_LOG\_REPLICATION\_FACTOR: 2 

 KAFKA\_TRANSACTION\_STATE\_LOG\_MIN\_ISR: 1 

 KAFKA\_DEFAULT\_REPLICATION\_FACTOR: 2 

 KAFKA\_MIN\_INSYNC\_REPLICAS: 1 

 KAFKA\_GROUP\_INITIAL\_REBALANCE\_DELAY\_MS: 0 

 KAFKA\_AUTO\_CREATE\_TOPICS\_ENABLE: "false" 

 volumes: 

 \- kafka-data:/var/lib/kafka/data 

 \- /opt/monitoring/jmx:/opt/monitoring/jmx:ro 

 healthcheck: 

 test: 

 \- CMD-SHELL 

 \- env \-u JAVA\_TOOL\_OPTIONS kafka-broker-api-versions \--bootstrap-server  localhost:9092 \>/dev/null 2\>&1 

 interval: 10s  
 timeout: 5s 

 retries: 10 

 start\_period: 30s 

volumes: 

 zookeeper-data: 

 zookeeper-log: 

 kafka-data: 

levantar el compose  

docker compose \-f docker-compose.broker.yaml \--env-file broker-b.env up \-d docker compose \-f docker-compose.broker.yaml \--env-file broker-b.env ps Sin \`--profile zk\`: kafka-2 no levanta ZooKeeper, usa el de kafka-1. 

Paso 3: Verificar la integracion de broker  

\`\`\`bash 

docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  exec \-T kafka kafka-broker-api-versions \--bootstrap-server 10.10.0.60:9092 \| grep  'rack: null' 

\`\`\` 

Deben aparecer \*\*dos\*\* brokers, \`id: 1\` e \`id: 2\`. Si solo aparece uno: 

• kafka-2 no resuelve/usa ZK\_CONNECT=10.10.0.60:2181. 

• El SG de los brokers no permite 2181 desde la VPC. 

• Revisa docker logs kafka en kafka-2. 

Paso 4 Crear topics 

Auto-create está deshabilitado a propósito para controlar particiones y replicación: 

\`\`\`bash 

docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  exec kafka kafka-topics \--bootstrap-server 10.10.0.60:9092 \\ 

 \--create \--topic ventas-raw \--partitions 4 \--replication-factor 2 docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  
 exec kafka kafka-topics \--bootstrap-server 10.10.0.60:9092 \\  \--create \--topic ventas-agregadas \--partitions 2 \--replication-factor 2 

docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  exec kafka kafka-topics \--bootstrap-server 10.10.0.60:9092 \\  \--create \--topic ventas-raw-dlq \--partitions 4 \--replication-factor 2 \`\`\` 

Verifica líderes e ISR (cada partición debe mostrar \`Replicas: 1,2\` e \`Isr: 1,2\`): 

\`\`\`bash 

docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  exec kafka kafka-topics \--bootstrap-server 10.10.0.60:9092 \\  \--describe \--topic ventas-raw 

\`\`\` 

Paso 5 Levantar la app (EC2 app) 

nano app.env 

\# EC2 app: productor y consumidor 

KAFKA\_BOOTSTRAP=10.10.0.60:9092,10.10.0.88:9092 \<- IPS y Puertos de los NODOS RAW\_TOPIC=ventas-raw 

AGG\_TOPIC=ventas-agregadas 

DLQ\_TOPIC=ventas-raw-dlq 

GROUP\_ID=ventas-aggregator 

WINDOW\_SECONDS=60 

WINDOW\_GRACE\_SECONDS=0 

PRODUCE\_INTERVAL=1.0 

PRODUCER\_MAX\_EVENTS=0 

CUSTOMER\_POOL=200 

APP\_PRIVATE\_IP=10.10.0.78 \<- IP PRIVADA de la Instancia de la APP  
docker-compose.app.yaml 

\$ cat docker-compose.app.yaml 

name: ventas-app 

services: 

 producer: 

 build: ./app 

 command: \["java", "-cp", "/app/app.jar", "cl.duoc.ventas.ProducerApp"\]  env\_file: 

 \- app.env 

 environment: 

 JAVA\_TOOL\_OPTIONS: "-javaagent:/opt/monitoring/jmx/jmx\_prometheus\_javaagent 1.7.0.jar=9406:/opt/monitoring/jmx/config.yml" 

 ports: 

 \- "\${APP\_PRIVATE\_IP:?define APP\_PRIVATE\_IP en app.env}:9406:9406"  volumes: 

 \- /opt/monitoring/jmx:/opt/monitoring/jmx:ro 

 restart: unless-stopped 

 consumer: 

 build: ./app 

 command: \["java", "-cp", "/app/app.jar", "cl.duoc.ventas.StreamsApp"\]  env\_file: 

 \- app.env 

 environment: 

 JAVA\_TOOL\_OPTIONS: "-javaagent:/opt/monitoring/jmx/jmx\_prometheus\_javaagent 1.7.0.jar=9407:/opt/monitoring/jmx/config.yml"  
 ports: 

 \- "\${APP\_PRIVATE\_IP:?define APP\_PRIVATE\_IP en app.env}:9407:9407"  volumes: 

 \- /opt/monitoring/jmx:/opt/monitoring/jmx:ro 

 restart: unless-stopped 

Levantar con docer-compose,  

docker compose \-f docker-compose.app.yaml \--env-file app.env up \-d \--build docker compose \-f docker-compose.app.yaml \--env-file app.env ps 

Dos contenedores con la misma imagen: 

• producer: envía una venta aleatoria cada \~1 s a ventas-raw. 

• consumer: Kafka Streams lee ventas-raw, agrega por tienda usando eventTime en  ventanas tumbling, publica en ventas-agregadas y envía eventos inválidos a ventas raw-dlq. 

La app valida al inicio las variables numéricas y rechaza valores vacíos, inválidos o fuera de  rango. PRODUCE\_INTERVAL debe ser \> 0 y \<= 86400  

segundos; PRODUCER\_MAX\_EVENTS \>= 0 (0 significa sin límite); CUSTOMER\_POOL \>  0; WINDOW\_SECONDS \> 0; WINDOW\_GRACE\_SECONDS \>= 0\. Topics,  

bootstrap, GROUP\_ID y STREAMS\_STATE\_DIR no pueden estar vacíos; los tres topics deben  ser distintos. 

eventTime debe ser un instante ISO-8601, por ejemplo 2026-10-31T12:00:03.512Z. Un  evento con JSON, timestamp o datos de venta inválidos se conserva en la DLQ como JSON  con sourceTopic, originalKey, rawValue y error. Eventos válidos pero más tardíos  que WINDOW\_GRACE\_SECONDS no forman parte del agregado y no se consideran  inválidos. 

Ver logs del productor: 

| docker compose \-f docker-compose.app.yaml \--env-file app.env logs \-f  producer |
| :---- |

Salida esperada (una línea JSON por venta):

| {"eventId": "...", "eventTime": "2026-10-31T12:00:03.512Z", "store": "Paris Costanera Center", "category": "ropa", "quantity": 2, "totalClp": 39980, "customerId": "cliente-0042", ...} |
| :---- |

El consumer no imprime los agregados: los escribe en ventas-agregadas. Revisa su  estado y errores con: 

| docker compose \-f docker-compose.app.yaml \--env-file app.env logs \-f  consumer |
| :---- |

Para ver los agregados en vivo (desde kafka-1): 

| docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  exec kafka kafka-console-consumer \--bootstrap-server 10.10.0.60:9092  \\   \--topic ventas-agregadas \--property print.key=true |
| :---- |

Cada cierre de ventana emite un JSON por tienda: 

| {"window\_start": "2026-10-31T12:00:00Z", "window\_end": "2026-10- 31T12:01:00Z", "store": "Paris Costanera Center", "sales\_count": 12, "total\_clp": 458760, "avg\_ticket\_clp": 38230} |
| :---- |

Kafka Streams crea sus topics internos (repartition del rekey por tienda y changelog del  state store) con replication-factor=2. Verifícalo: 

| docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  exec \-T kafka kafka-topics \--bootstrap-server 10.10.0.60:9092 \--list  \\   \| grep \-E 'ventas-por-tienda\|ventas-aggregator' |
| :---- |

Deben aparecer tres topics con prefijo ventas-aggregator: ...-ventas-por-tienda repartition (rekey por tienda), ...-ventas-por-tienda-changelog (respaldo del state store)  y ...-KTABLE-SUPPRESS-STATE-STORE-\*-changelog (buÄer de supresión; el número  final depende del orden de la topología), todos con RF 2\. 

Para inspeccionar eventos inválidos enviados a la DLQ:

| docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  exec kafka kafka-console-consumer \--bootstrap-server 10.10.0.60:9092 \\  \--topic ventas-raw-dlq \--from-beginning \--max-messages 10 \\  \--property print.key=true |
| :---- |

Paso 6\. Verificar el flujo 

Mensajes crudos (desde kafka-1): 

| docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  exec kafka kafka-console-consumer \--bootstrap-server 10.10.0.60:9092 \\  \--topic ventas-raw \--from-beginning \--max-messages 5 |
| :---- |

Agregados: 

| docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  exec kafka kafka-console-consumer \--bootstrap-server 10.10.0.60:9092 \\  \--topic ventas-agregadas \--from-beginning \--max-messages 5 |
| :---- |

Consumer group y lag: 

| docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  exec kafka kafka-consumer-groups \--bootstrap-server 10.10.0.60:9092 \\  \--describe \--group ventas-aggregator |
| :---- |

ventas-raw tiene 4 particiones y un solo consumidor: ese consumidor recibe las 4  asignaciones. LAG debe mantenerse bajo; si crece, el productor va más rápido de lo que el  consumidor procesa. 

Para ver rebalanceo, escala el consumer a 2 (reparte 2 y 2 particiones):

| docker compose \-f docker-compose.app.yaml \--env-file app.env up \-d \--scale  consumer=2 |
| :---- |

Al agregar la segunda instancia, Kafka Streams reasigna tareas (particiones \+ state stores)  en 2 y 2\. La nueva instancia restaura su estado desde el changelog; durante ese restore los  agregados pueden atrasarse unos segundos. Con 4 particiones hay 4 tareas: un quinto  consumer recién quedaría ocioso (con 3 se reparten 2/1/1). 

Paso 7\. Prueba de fallo de broker 

En kafka-2: 

| docker compose \-f docker-compose.broker.yaml \--env-file broker-b.env stop  kafka |
| :---- |

En kafka-1: 

| docker compose \-f docker-compose.broker.yaml \--env-file broker-a.env \\  exec \-T kafka kafka-topics \--bootstrap-server 10.10.0.60:9092 \\  \--describe \--topic ventas-raw \| grep Isr |
| :---- |

Verás ISR con un solo broker. La app sigue produciendo y consumiendo  

porque min.insync.replicas=1 y queda una réplica por partición. Reinicia: 

| docker compose \-f docker-compose.broker.yaml \--env-file broker-b.env start  kafka |
| :---- |

En unos segundos el ISR vuelve a 1,2.

[image1]: <data:image/png;base64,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>

[image2]: <data:image/png;base64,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>