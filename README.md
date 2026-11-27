# Cine Nocturno

Aplicación web para consultar películas, revisar funciones y reservar asientos.

## Tecnologías utilizadas

- **React y Vite:** interfaz web.
- **Java 17 y Spring Boot:** servicios backend y lógica de negocio.
- **MySQL en Amazon RDS:** almacenamiento de funciones y reservas.
- **Firebase Authentication:** inicio de sesión con Google.
- **RabbitMQ:** procesamiento de eventos de tickets, notificaciones y auditoría, con colas de mensajes fallidos (DLQ).
- **Docker Compose:** ejecución local de RabbitMQ.
- **AWS EC2, Ubuntu y Nginx:** despliegue de la aplicación y publicación mediante HTTPS.

## Arquitectura

El frontend React se sirve mediante Nginx en EC2. Nginx también actúa como proxy HTTPS para la API. El backend se comunica con el servicio de lógica de negocio, que utiliza MySQL en RDS. RabbitMQ procesa los eventos de forma asíncrona.

## Evolución del proyecto

En la primera entrega no conseguimos dejar operativo el servidor AWS. Para esta segunda entrega se logró desplegar la aplicación en EC2, configurar HTTPS, conectar la base de datos y validar los flujos principales de autenticación y reservas.

## Pruebas realizadas

- Acceso web mediante HTTPS y redirección desde HTTP.
- Consulta del catálogo de funciones.
- Autenticación y operaciones de reserva y cancelación.
- Actualización de los asientos disponibles.
- Arranque automático de los servicios tras reiniciar EC2.
- Validación del clúster RabbitMQ y sus seis colas.
- Pruebas controladas de mensajes inválidos que fueron enviados a las tres DLQ.

Las pruebas de mensajes fallidos confirmaron el rechazo y enrutamiento hacia las DLQ. No representan una validación completa de todos los escenarios de reintento del negocio.

## Estructura del proyecto

- `cine-frontend/`: aplicación React.
- `cine-backend/`: API, autenticación y publicación de eventos.
- `cine-core/`: lógica de funciones y reservas.
- `cine-rabbit-admin/`: servicio de administración de RabbitMQ protegido por clave.
- `docker-compose.yml`: configuración de RabbitMQ para desarrollo local.
- `infra/rabbitmq/`: configuración de RabbitMQ.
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

