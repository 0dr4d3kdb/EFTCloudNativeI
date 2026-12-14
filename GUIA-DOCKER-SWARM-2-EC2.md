Guía breve: unir 2 EC2 con Docker Swarm 

Esta guía prepara el clúster de cómputo para el examen. Kafka permanece en sus dos EC2  dedicadas; Docker Swarm ejecuta frontends, BFF, CRUD y microservicios de  procesamiento. PostgreSQL debe conservar sus datos fuera de los discos efímeros de los  workers; para AWS se propone RDS PostgreSQL privado. 

Topología base 

| Nodo Rol Swarm Responsabilidad |  |  |
| :---- | ----- | :---- |
| **swarm  manager-1** | Manager fijo  | Mantiene el estado del clúster. Se deja fuera del ASG de  workers para que un scale-in no lo termine. |
| **swarm  worker-1** | Worker  | Ejecuta servicios asignados por el manager; es la  primera instancia del ASG de workers. |
| **EC2 adicional**  | Worker   escalado | Segunda instancia del ASG de workers; se incorpora  durante scale-out. |

Con dos EC2 se usa **un manager y un worker**. No configures dos managers: con dos  managers no existe tolerancia a la pérdida de uno porque Raft necesita mayoría. El clúster  base tiene un manager como punto único de administración. Docker recomienda tres o  cinco managers para alta disponibilidad; el nodo que agrega el ASG debe ser worker, a  menos que se rediseñe intencionalmente el quorum. 

Diseño de subredes que se evalúa 

La clasificación de una subnet depende de su tabla de rutas, no del nombre  asignado, MapPublicIpOnLaunch ni de que una EC2 tenga dirección pública. Una  subnet es pública si su route table tiene ruta hacia un Internet Gateway; es privada si no  tiene esa ruta directa. Para que una EC2 reciba conexiones desde Internet también se  requieren direccionamiento público y reglas de seguridad apropiadas. Una subnet privada  puede tener salida controlada por NAT, mientras que una subnet aislada de datos no tiene  salida por defecto.

| Capa Colocación objetivo Rutas y exposición |  |  |
| :---- | :---- | :---- |
| **Pública, en   dos AZ** | ALB público HTTPS para servir  los frontends; NAT Gateway  opcional | 0.0.0.0/0 → IGW. No poner  RDS, Kafka ni EC2 de Swarm aquí. |
| **Privada de   aplicación, en  dos AZ** | Swarm manager fijo, worker(s)  del ASG, ALB interno/VPC Link  targets; EC2 Kafka privadas | Sin ruta directa al IGW. Para  egress, elegir y justificar NAT o  VPC endpoints. |

| Privada de   datos, en dos  AZ | RDS PostgreSQL / DB subnet  group | Sin IP pública; solo tráfico local  desde el SG de aplicación al  puerto 5432. Sin ruta por defecto  a IGW/NAT. |
| :---- | :---- | :---- |
| **Endpoints   privados** | SSM/ssmmessages, ECR y S3  según necesidad | HTTPS 443 desde instancias  privadas a los endpoints. Permitir  sólo los SG/subnets que   correspondan. |

API Gateway es un servicio administrado fuera de las subnets de la VPC; se conecta al ALB  interno por VPC Link. El ALB público recibe HTTPS desde usuarios y enruta al servicio  frontend en Swarm. El ALB interno sólo acepta el tráfico del VPC Link y dirige al BFF. Los SG  deben permitir únicamente esos caminos y las dependencias Swarm→Kafka (9092) y  Swarm→RDS (5432). Kafka (9092), ZooKeeper (2181) y RDS no se exponen a Internet. 

Las EC2 privadas se pueden administrar con **AWS Systems Manager Session Manager** en  vez de abrir SSH. Adjunta un instance profile con los permisos requeridos, instala/activa  SSM Agent y permite egress TLS 443 a los endpoints SSM. Para operar desde el  computador se instala AWS CLI y Session Manager plugin; luego: 

| aws ssm start-session \--target \<INSTANCE\_ID\> |
| :---- |

Si las EC2 no tienen NAT, crea interface endpoints de SSM y ssmmessages;  añade ec2messages cuando la región/agente aún lo requiera. Para extraer imágenes  desde ECR sin NAT, considera ecr.api, ecr.dkr y el gateway endpoint de S3. Los  endpoints deben tener DNS privado y SG que permita 443 desde las instancias. 

Usa el DNS nativo del ALB para acceder al frontend. AWS resuelve ese nombre a las  direcciones actuales de los nodos del ALB y actualiza el registro cuando cambian. Si  necesitas un dominio propio, configura un Alias de Route 53 hacia el ALB; no fijes sus IP en  registros A. 

Acceso web de la demostración 

| terraform output \-raw frontend\_url |
| :---- |

Abre el DNS nativo del ALB, que Terraform entrega en frontend\_url:  
El navegador llega al ALB en las subnets públicas. El ALB reenvía al puerto  publicado 8080 del worker Swarm en una subnet privada. El NAT Gateway da egress a las  EC2 privadas; no recibe tráfico entrante de aplicación. El listener de esta demostración  usa HTTP y no tiene certificado TLS. 

1\. Preparar red y hosts 

1\. Ubica las EC2 en la misma VPC y permite comunicación privada entre ellas. Usa IP  privada estable o DNS privado. 

2\. Instala Docker Engine en ambas instancias y verifica que tengan versiones  compatibles. Habilita el servicio Docker al arrancar. 

3\. Asocia el mismo Security Group de Swarm o reglas equivalentes que se refieran al  SG de los nodos, no a Internet. 

4\. Revisa que las EC2 puedan acceder al clúster Kafka por TCP 9092 y PostgreSQL por  TCP 5432, usando sus SG de destino. No publiques esos puertos al público. 

Reglas necesarias entre los nodos Swarm: 

| Puerto/protocolo Uso Origen recomendado |  |  |
| :---- | :---- | :---- |
| **TCP 2377**  | Control del clúster; workers hacia el manager  | SG de los nodos Swarm |
| **TCP y UDP 7946**  | Descubrimiento y comunicación entre nodos  | SG de los nodos Swarm |
| **UDP 4789**  | Tráfico de redes overlay/VXLAN  | SG de los nodos Swarm |

No abras 2377, 7946 ni 4789 a 0.0.0.0/0. Para overlay cifrada, revisa además los  requisitos de ESP/IP protocol 50 de Docker. Administra EC2 con SSM o SSH restringido. 

2\. Crear el manager y unir el worker 

En swarm-manager-1, usa su IP privada: 

| docker swarm init \--advertise-addr \<IP\_PRIVADA\_MANAGER\>  docker node ls |
| :---- |

Obtén el comando para agregar un worker: 

| docker swarm join-token worker |
| :---- |

En swarm-worker-1, ejecuta el comando que entrega el manager. Su formato es:

| docker swarm join \--token \<TOKEN\_WORKER\> \<IP\_PRIVADA\_MANAGER\>:2377 |
| :---- |

Vuelve al manager y verifica ambos nodos: 

| docker node ls  docker info \--format '{{.Swarm.LocalNodeState}}' |
| :---- |

El manager debe figurar Leader, y el worker, Ready y Active. Trata el token como una  credencial administrativa: no lo guardes en Git, AMI, user-data ni logs. Si se expone, rótalo  con docker swarm join-token \--rotate worker; los workers ya unidos no  necesitan reingresar, pero usa el nuevo token para futuras instancias. 

3\. Crear una red para los servicios 

Ejecuta en el manager: 

| docker network create \--driver overlay \--attachable examen-backend docker network ls |
| :---- |

Conecta BFF, CRUD y procesadores a la overlay apropiada. Separa redes públicas de  entrada y redes internas de datos si la solución lo requiere. PostgreSQL, Kafka y los  servicios internos no necesitan puertos publicados a Internet. 

4\. Preparar y desplegar servicios 

Swarm necesita imágenes disponibles en cada nodo. Construye las imágenes en CI o en  un equipo de build, etiquétalas y publícalas en ECR o en otro registry privado. docker  stack deploy despliega referencias image; no uses build: esperando que el  manager compile los Dockerfiles. 

Ejemplo de flujo:

| docker build \-t \<REGISTRY\>/examen/bff:\<TAG\> ./bff  docker push \<REGISTRY\>/examen/bff:\<TAG\>  docker stack deploy \--with-registry-auth \-c stack.yml examen docker stack services examen  docker stack ps examen |
| :---- |

Usa etiquetas inmutables por versión, health checks, límites y reservas de CPU/memoria y  secretos de Swarm para credenciales en runtime. En un stack de ejemplo, la definición de  imagen se ve así: 

| services:   bff:   image: \<REGISTRY\>/examen/bff:\<TAG\>   networks:   \- examen-backend   deploy:   replicas: 2   restart\_policy:   condition: on-failure   update\_config:   order: start-first   rollback\_config:   order: stop-first  networks:   examen-backend:   external: true |
| :---- |

No escales PostgreSQL como un servicio stateless. En este diseño, RDS PostgreSQL  mantiene la persistencia; su SG acepta 5432 desde el SG de Swarm. Guarda las  credenciales con AWS Secrets Manager/SSM o Docker secrets y define migraciones y  respaldos. 

Para que API Gateway alcance el BFF sin exponer los servicios internos, usa una  integración privada mediante VPC Link hacia un ALB interno que enrute al puerto  publicado del servicio BFF. El frontend puede servirse mediante un endpoint HTTPS  separado. API Gateway valida el access token JWT de Entra ID; no uses el ID token como  token de autorización de la API. 

5\. Agregar una EC2 mediante Auto Scaling 

Un Auto Scaling Group no convierte automáticamente una instancia nueva en worker. La  instancia requiere bootstrap, conectividad con el manager, un token worker y una acción  para completar su ciclo de lanzamiento. Además, Swarm no trae un autoescalador de  tasks basado en CPU/lag: el ASG agrega la EC2 y una acción/controlador separado debe  aumentar réplicas cuando la carga lo requiera.  
1\. Mantén swarm-manager-1 como EC2 fija. Prepara un Launch Template para  workers con la misma AMI, Docker Engine, configuración de logging y monitoreo.  Usa un IAM instance profile de mínimo privilegio. 

2\. Define un ASG de workers con capacidad mínima/deseada de una instancia y  máximo de dos para el ejercicio. Así el Swarm parte con dos EC2 totales (manager \+  worker) y puede sumar una tercera EC2 worker. 

3\. Durante el arranque, el script instala/activa Docker, consulta la IP privada o DNS del  manager y recupera el token worker desde Parameter Store SecureString o Secrets  Manager usando el role de la instancia. Ejecuta docker swarm join y valida el  estado del nodo. 

4\. Usa un lifecycle hook para no marcar la instancia InService hasta que el  bootstrap y la unión terminen. Si falla, reporta el fallo y evita recibir tráfico. 5\. Configura una política de escalado a partir de una métrica visible, por ejemplo  CPU/uso de memoria del grupo o un backlog/consumer lag publicado como métrica  de CloudWatch. Define warm-up y cooldown para evitar oscilación. 

6\. Antes de terminar una instancia worker al escalar hacia abajo, marca el  nodo Drain, deja que Swarm reprograme las tareas y luego completa el lifecycle  hook. El manager fijo queda fuera del ASG de workers. 

En esta guía del examen, el lifecycle hook de lanzamiento es un requisito de diseño. La  demo Terraform de NGINX usa una grace period ELB de 30 minutos, no implementa el hook  de lanzamiento y crea la especificación del servicio en el manager antes de que llegue el  worker. Así evita el ciclo “el worker debe unirse para crear el servicio / el target debe estar  saludable para conservar el worker”. Esta simplificación de la demo no sustituye el  requisito de la entrega. 

El nuevo worker agrega capacidad, pero Swarm no garantiza que las tareas existentes se  redistribuyan automáticamente solo porque apareció un nodo. El servicio debe tener  réplicas y restricciones de placement compatibles; comprueba la ubicación con docker  service ps examen\_\<servicio\>. 

6\. Pruebas que deben quedar registradas

| docker node ls  docker service ls  docker service ps examen\_ms-procesamiento  docker service scale examen\_ms-procesamiento=3  docker service ps examen\_ms-procesamiento |
| :---- |

Registra el estado antes y después del scale-out: nodos Ready, cantidad de réplicas,  ubicación de tasks, health checks y acceso al BFF. Verifica también que los workers llegan  a Kafka y RDS por red privada y que el frontend llama a API Gateway con un access token  válido. 

Como evidencia de diseño de red, captura las route tables de las subnets pública, privada  de aplicación y privada de datos; muestra las asociaciones de subnets, SG de  ALB/Swarm/Kafka/RDS y que las EC2 privadas se administran por SSM sin SSH público.  Explica por qué el DNS nativo del ALB evita fijar sus IP y cuándo usarías un Alias de Route  53\. 

Límites que deben explicarse en la defensa 

• Dos EC2 con un manager permiten practicar Swarm, pero **no** ofrecen alta  disponibilidad del plano de control. Si el manager cae, el worker puede seguir  ejecutando tareas, pero no habrá manager disponible para administrar o  reprogramar el clúster. 

• El Auto Scaling Group requiere bootstrap seguro, lifecycle hooks y drenaje. No es  autoscalado automático de contenedores por el solo hecho de usar Swarm. • El escalado de frontends/BFF/procesadores no aumenta el número de brokers  Kafka. Kafka conserva dos EC2 y RF no puede superar el número de brokers  disponibles. 

• Los volúmenes locales de un worker no se replican al mover una tarea. PostgreSQL  persistente va fuera del almacenamiento efímero de Swarm. 

• La asignación de venta debe tolerar reintentos. El outbox, los consumidores  idempotentes y la deduplicación por eventId evitan inconsistencias y dobles  conteos. 

Fuentes oficiales 

• Docker: unir nodos a un Swarm 

• Docker: redes overlay y puertos 

• Docker: desplegar stacks 

• Docker: secretos de Swarm 

• AWS: integración privada de HTTP API Gateway con ALB/NLB mediante VPC Link • AWS: JWT authorizer para API Gateway 

• Microsoft: OAuth Authorization Code \+ PKCE para SPA 

• AWS: lifecycle hooks de EC2 Auto Scaling 

• AWS: RDS para PostgreSQL 

• AWS: Session Manager y plugin para sesiones 

• AWS: VPC endpoints privados para Systems Manager  
• AWS: VPC endpoints de ECR y S3 para image pulls