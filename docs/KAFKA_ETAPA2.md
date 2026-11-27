# Etapa 2 – Infraestructura Kafka (EP6)

## Archivos nuevos (nada existente fue modificado)
| Archivo | Para qué |
|---|---|
| `docker-compose.kafka.yml` | 3 Zookeeper, 3 brokers, Kafka UI y `kafka-init` |
| `infra/kafka/crear-topicos.sh` | Crea los 2 tópicos (3 particiones, 3 réplicas) |
| `.gitattributes` | Fuerza saltos de línea LF en `.sh` (evita errores en Windows) |

## Levantar
```
docker compose -f docker-compose.kafka.yml up -d
docker compose -f docker-compose.kafka.yml ps
docker logs cine-kafka-init
```
RabbitMQ sigue con su propio archivo: `docker compose up -d` (no se tocan entre sí).

## Qué debes ver
- `ps`: 3 zookeeper y 3 kafka en `running`/`healthy`; `kafka-init` termina en `Exited (0)`.
- Kafka UI → http://localhost:8090 → Brokers: **3**; Topics: `cine.reservas.eventos` y `cine.funciones.ocupacion` con **3 partitions** y **replication factor 3**.
- Estado del ensemble Zookeeper:
  `docker exec cine-zookeeper1 bash -c "echo srvr | nc localhost 2181 | grep Mode"` → uno `leader`, dos `follower`.
- CLI: `docker exec cine-kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe`

## Prueba de tolerancia a fallos (para la demo)
```
docker stop cine-kafka2
docker exec cine-kafka1 kafka-topics --bootstrap-server kafka1:9092 --describe --topic cine.reservas.eventos
docker start cine-kafka2
```
Con 1 broker caído, el ISR baja a 2 y todo sigue funcionando (min.insync.replicas=2).

## Conexión desde los microservicios (etapa 3)
- Desde tu PC (apps Spring en local): `localhost:29092,localhost:29093,localhost:29094`
- Desde otros contenedores: `kafka1:9092,kafka2:9092,kafka3:9092`

## Justificación técnica
- **3 Zookeeper:** ensemble por quórum (mayoría = 2). Tolera la caída de 1 nodo. Con 2 nodos no ganas tolerancia, con 3 sí.
- **3 brokers:** permite factor de replicación 3 (una copia por broker) y sigue operando con 1 caído.
- **3 particiones:** hasta 3 consumidores del mismo grupo leen en paralelo, uno por partición; una por broker reparte la carga.
- **3 réplicas:** cada partición existe en los 3 brokers; si uno cae, otro asume como líder sin perder datos.
- **min.insync.replicas=2 + acks=all (en el productor):** un mensaje se confirma solo si está en al menos 2 copias.
- **`cine.reservas.eventos`** (`cleanup.policy=delete`, retención 7 días): historial de eventos de reserva creada/cancelada; sirve para auditoría y analítica.
- **`cine.funciones.ocupacion`** (`cleanup.policy=compact`): guarda solo el último estado por clave (`funcionId`), ideal para "asientos ocupados actuales".
- **Auto-create de tópicos desactivado:** la configuración queda definida y repetible, no accidental.

## Estado de prueba
- YAML validado (sintaxis) y servicios/IDs revisados. **NO probado con Docker** (no hay Docker en mi entorno): la primera ejecución real la haces tú.
