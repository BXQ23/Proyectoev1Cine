# Cine Nocturno

Aplicación web para consultar películas, revisar funciones y reservar asientos.

## Tecnologías utilizadas

- **React y Vite:** interfaz web.
- **Java 17 y Spring Boot:** servicios backend y lógica de negocio.
- **MySQL en Amazon RDS:** almacenamiento de funciones y reservas.
- **Firebase Authentication:** inicio de sesión con Google.
- **RabbitMQ:** clúster de 2 nodos que procesa eventos de tickets, notificaciones y auditoría, con colas de mensajes fallidos (DLQ).
- **Apache Kafka:** 3 nodos Zookeeper, 3 brokers y Kafka UI para el historial de reservas y la ocupación de funciones.
- **Amazon API Gateway (HTTP API):** punto de entrada de la API; valida el JWT de Firebase antes de llegar al backend.
- **Docker Compose:** RabbitMQ y Kafka (local y en EC2).
- **AWS EC2, Ubuntu y Nginx:** despliegue de la aplicación y publicación del frontend mediante HTTPS (Let's Encrypt sobre un dominio DuckDNS).

## Arquitectura

El frontend React se sirve como archivos estáticos mediante Nginx en EC2, con HTTPS. Toda llamada a la API pasa por **Amazon API Gateway**: la ruta pública `GET /api/public/{proxy+}` no pide token y `ANY /api/{proxy+}` tiene un autorizador JWT (`firebase-jwt`) que valida el emisor y la audiencia de Firebase y rechaza los tokens inválidos con 401. El backend vuelve a validar el JWT y decide los permisos (por ejemplo, 403 al cancelar una reserva ajena). El backend se comunica con el servicio de lógica de negocio, que utiliza MySQL en RDS. RabbitMQ y Kafka procesan los eventos de forma asíncrona.

```
Navegador -> Nginx (frontend) 
          -> API Gateway (JWT) -> cine-backend -> cine-core -> RDS MySQL
                                       |             |
                                    RabbitMQ       Kafka
```

## Evolución del proyecto

En la primera entrega no conseguimos dejar operativo el servidor AWS. Para esta segunda entrega se logró desplegar la aplicación en EC2, configurar HTTPS, conectar la base de datos y validar los flujos principales de autenticación y reservas.

## Pruebas realizadas

- Acceso web mediante HTTPS y redirección desde HTTP.
- Consulta del catálogo de funciones.
- Autenticación y operaciones de reserva y cancelación.
- Actualización de los asientos disponibles.
- Arranque de todos los servicios con `infra/aws/start.sh`.
- API Gateway: ruta pública con 200, petición sin token con 401, token falso (`Bearer abc`) con 401 `invalid_token`, y `GET /api/reservas` con el JWT real de Firebase con 200.
- Reserva creada desde el frontend (201) y cancelación de una reserva ajena rechazada con 403.
- Validación del clúster RabbitMQ y sus seis colas.
- Pruebas controladas de mensajes inválidos que fueron enviados a las tres DLQ.

Las pruebas de mensajes fallidos confirmaron el rechazo y enrutamiento hacia las DLQ. No representan una validación completa de todos los escenarios de reintento del negocio.

## Estructura del proyecto

- `cine-frontend/`: aplicación React.
- `cine-backend/`: API, autenticación y publicación de eventos.
- `cine-core/`: lógica de funciones y reservas.
- `cine-rabbit-admin/`: servicio de administración de RabbitMQ (colas, exchanges y bindings) protegido por clave.
- `cine-kafka-admin/`: servicio de administración de Kafka (tópicos y configuraciones) protegido por clave.
- `docker-compose.yml`: clúster RabbitMQ de 2 nodos.
- `docker-compose.kafka.yml`: Zookeeper x3, brokers x3 y Kafka UI.
- `infra/rabbitmq/`: configuración de RabbitMQ.
- `infra/kafka/`: creación de tópicos.
- `infra/aws/start.sh`: arranque de todos los servicios en la EC2.
- `presentacion/`: presentación de la segunda evaluación y capturas de evidencia.

## Configuración y seguridad

Los archivos `.env.example` contienen ejemplos de variables para configurar el entorno local. No se deben subir contraseñas reales, tokens, claves privadas ni archivos de credenciales de Firebase Admin.

Las credenciales de producción se configuran fuera del repositorio.

## Kafka (EP6)

Apache Kafka complementa a RabbitMQ: RabbitMQ sigue procesando auditoría, tickets y notificaciones; Kafka guarda el historial de eventos de reservas y el estado de ocupación de cada función.

### Infraestructura

- `docker-compose.kafka.yml`: 3 nodos Zookeeper, 3 brokers Kafka y Kafka UI (http://localhost:8090).
- `infra/kafka/crear-topicos.sh`: crea los 2 tópicos, cada uno con 3 particiones y 3 réplicas.
  - `cine.reservas.eventos`: `cleanup.policy=delete`, retención de 7 días, `min.insync.replicas=2`.
  - `cine.funciones.ocupacion`: `cleanup.policy=compact`, `min.insync.replicas=2`.

### Flujo de eventos

1. `cine-core` guarda la reserva y publica un evento en `cine.reservas.eventos` (clave = `funcionId`, para mantener el orden por función).
2. El grupo `cine-ocupacion-group` (3 consumidores en `cine-core`) actualiza los asientos disponibles y publica el nuevo estado en `cine.funciones.ocupacion`.
3. `cine-backend` consume con dos grupos distintos: `cine-analitica-group` (cuenta reservas) y `cine-alertas-group` (alerta cuando quedan pocos asientos).

Los consumidores reintentan 2 veces; los payloads inválidos no se reintentan y se descartan con un log, sin bloquear la partición.

### Cómo ejecutarlo en local

```
docker compose -f docker-compose.kafka.yml up -d
docker compose up -d
cd cine-core && mvn spring-boot:run
cd cine-backend && mvn spring-boot:run
```

Variable opcional: `KAFKA_BOOTSTRAP_SERVERS` (por defecto `localhost:29092,localhost:29093,localhost:29094`).

### Pruebas realizadas

- Levantamiento del clúster y creación de los 2 tópicos con 3 particiones y 3 réplicas (verificado con `kafka-topics --describe` y en Kafka UI).
- Reserva y cancelación con actualización de los asientos disponibles (40 a 39 y de vuelta).
- Consumer groups, offsets y lag: con `cine-backend` detenido el lag subió a 3 y, al reiniciarlo, volvió a 0 sin pérdida de mensajes.
- Pruebas unitarias de la lógica de ocupación, analítica y alertas (`mvn test` en `cine-core` y `cine-backend`).

No se probó la caída de un broker ni la deduplicación de eventos: el consumidor entrega al menos una vez, así que un reproceso podría restar un asiento dos veces.

Más detalle en `docs/KAFKA_ETAPA2.md` y `docs/KAFKA_ETAPA3.md`.

## Mensajes fallidos (DLQ)

Cada una de las 3 colas (`cine.notificaciones.queue`, `cine.tickets.queue`, `cine.auditoria.queue`) envía sus mensajes rechazados a su DLQ (`*.dlq`) tras un reintento. Un listener por DLQ registra en el log cada mensaje no entregado, con su cola de origen, el motivo y el contenido:

- `cine-backend`: DLQ de notificaciones y de tickets (`DeadLetterConsumer`).
- `cine-core`: DLQ de auditoría (`DeadLetterConsumer`).

Con `APP_DLQ_LISTENER_ENABLED=false` los listeners no se crean y los mensajes quedan en la DLQ para verlos en el panel de RabbitMQ.

## Administradores

Ambos escuchan solo en el propio servidor (no se abren en el Security Group) y exigen la cabecera `X-Admin-Key`.

**RabbitMQ (`cine-rabbit-admin`, puerto 8082):** `GET /admin/topology`, `POST|DELETE /admin/queues`, `POST|DELETE /admin/exchanges`, `POST|DELETE /admin/bindings`.

**Kafka (`cine-kafka-admin`, puerto 8083):**

| Método y ruta | Qué hace |
|---|---|
| `GET /admin/cluster` | Brokers y controlador |
| `GET /admin/topics` | Lista los tópicos con particiones y réplicas |
| `GET /admin/topics/{name}` | Detalle: líder, réplicas e ISR por partición y configuraciones (`?all=true` incluye las heredadas) |
| `POST /admin/topics` | Crea un tópico (por defecto 3 particiones y 3 réplicas) |
| `PUT /admin/topics/{name}/config` | Modifica configuraciones, por ejemplo `retention.ms` |
| `PUT /admin/topics/{name}/partitions` | Aumenta las particiones |
| `DELETE /admin/topics/{name}` | Elimina un tópico |

Los tópicos internos (`__*`) y los dos del sistema no se pueden eliminar ni reparticionar desde la API.

```
KEY=local-kafka-admin-key-change-me
curl -H "X-Admin-Key: $KEY" localhost:8083/admin/topics
curl -X POST -H "X-Admin-Key: $KEY" -H "Content-Type: application/json" \
  -d '{"name":"cine.demo","partitions":3,"replicationFactor":3,"configs":{"retention.ms":"86400000"}}' \
  localhost:8083/admin/topics
curl -X PUT -H "X-Admin-Key: $KEY" -H "Content-Type: application/json" \
  -d '{"configs":{"retention.ms":"3600000"}}' localhost:8083/admin/topics/cine.demo/config
curl -X DELETE -H "X-Admin-Key: $KEY" localhost:8083/admin/topics/cine.demo
```

## Despliegue en EC2

```
export DB_HOST=<endpoint-de-la-rds>
git pull
for d in cine-core cine-backend cine-rabbit-admin cine-kafka-admin; do (cd $d && mvn -q package); done
./infra/aws/start.sh
```
