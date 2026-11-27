# Etapa 3 – Kafka integrado en los microservicios (EP6)

RabbitMQ NO se tocó: sigue publicando y consumiendo igual. Kafka se agrega en paralelo.

## Flujo completo (para la demo)
```
Frontend → cine-backend (BFF) → cine-core
                                  │ guarda la reserva en BD
                                  ├─► RabbitMQ (auditoría, notificaciones, tickets)   [igual que antes]
                                  └─► Kafka: cine.reservas.eventos   (clave = funcionId)
                                              │
              ┌───────────────────────────────┼───────────────────────────────┐
              ▼ grupo cine-ocupacion-group    ▼ grupo cine-analitica-group
        cine-core actualiza                  cine-backend cuenta reservas
        asientosDisponibles y publica        creadas/canceladas (log ANALITICA)
              │
              ▼ Kafka: cine.funciones.ocupacion (compactado, clave = funcionId)
              ▼ grupo cine-alertas-group
        cine-backend: log ALERTA si quedan ≤ 5 asientos
```
Resultado visible: al reservar, el número de asientos de la Cartelera baja (y sube al cancelar).

## Archivos
**cine-core (modificados):** `pom.xml` (spring-kafka), `application.properties` (config Kafka),
`ReservaInternalController.java` (publica a Kafka tras guardar/borrar), `CineCoreApplicationTests.java` (desactiva listeners Kafka en test y mockea el productor).
**cine-core (nuevos):** `dto/ReservaEventoDto`, `dto/OcupacionFuncionDto`, `service/OcupacionService`,
`messaging/kafka/ReservaKafkaProducer`, `messaging/kafka/OcupacionKafkaConsumer`, `config/KafkaErrorHandlingConfig`, test `OcupacionServiceTest`.
**cine-backend (modificados):** `pom.xml`, `application.properties`, `CineBackendApplicationTests`, `SecurityConfigTest` (solo la propiedad que desactiva listeners Kafka).
**cine-backend (nuevos):** `kafka/*` (DTO + parser), `service/AnaliticaReservasService`, `service/AlertaOcupacionService`,
`messaging/kafka/AnaliticaReservasConsumer`, `messaging/kafka/AlertaOcupacionConsumer`, `config/KafkaErrorHandlingConfig`, test `KafkaServicesTest`.

## Diseño de eventos (por qué cada campo)
**ReservaEvento** (`cine.reservas.eventos`): `eventId` (único, trazabilidad), `tipo` (CREADA/CANCELADA: decide restar o sumar),
`version` (evolucionar el esquema), `reservaId`, `funcionId` (qué función cambia; además es la clave), `usuario` (auditoría/analítica),
`asiento`, `occurredAt` (cuándo ocurrió de verdad).
**OcupacionFuncion** (`cine.funciones.ocupacion`): `funcionId` (clave), `pelicula` (alertas legibles sin consultar BD),
`asientosDisponibles` (estado resultante), `causa`, `eventoOrigenId` (trazabilidad), `occurredAt`.

## Por qué clave = funcionId
Kafka garantiza orden dentro de una partición. Con esa clave, todos los eventos de una función van a la misma partición,
así dos reservas de la misma función nunca se procesan en paralelo (sin condiciones de carrera al restar asientos),
y funciones distintas sí se reparten entre las 3 particiones.

## Consumer groups
- `cine-ocupacion-group` (cine-core, 3 hilos): reparte las 3 particiones → **balanceo de carga**.
- `cine-analitica-group` (cine-backend): grupo distinto sobre el mismo tópico → recibe **todos** los mensajes (publicar/suscribir).
- `cine-alertas-group` (cine-backend): consume el tópico de ocupación.
Dentro de un grupo, cada mensaje lo procesa un solo miembro; entre grupos distintos, todos reciben una copia.

## Errores y fiabilidad
- Productor: `acks=all` + idempotencia + 3 reintentos; con `min.insync.replicas=2` un mensaje se confirma solo con ≥2 copias.
- Consumidor: 2 reintentos con 1 s; payload inválido (JSON roto/campos faltantes) NO se reintenta; luego se descarta con log y la partición sigue.
- Si Kafka cae, la reserva igual se guarda (error en logs); no se rompe la respuesta HTTP.

## Cómo probarlo (PowerShell)
1. Kafka arriba (etapa 2) y RabbitMQ arriba: `docker compose up -d`.
2. Arrancar `cine-core` y luego `cine-backend` (con `APP_AUTH_MODE=dev` para pruebas locales).
3. Crear una reserva directo en cine-core:
```
Invoke-RestMethod -Method Post -Uri http://localhost:8081/internal/reservas -ContentType 'application/json' -Body '{"funcion":{"id":1},"usuario":"demo@test.com","asiento":"A1"}'
Invoke-RestMethod http://localhost:8081/internal/funciones
```
   La función 1 debe pasar de 40 a 39 asientos. En los logs de cine-core: "Evento Kafka publicado", "Kafka recibido", "Ocupación actualizada". En cine-backend: "ANALITICA" y "Ocupación función 1".
4. Kafka UI → Topics → `cine.reservas.eventos` → Messages (ves el JSON y la partición). Consumer Groups: los 3 grupos con su lag.
5. Cancelar: `Invoke-RestMethod -Method Delete -Uri http://localhost:8081/internal/reservas/1` → vuelve a 40.
6. Ver grupos, offsets y lag por CLI:
```
docker exec cine-kafka1 kafka-consumer-groups --bootstrap-server kafka1:9092 --describe --all-groups
```
7. **Demo de lag:** detén cine-backend, crea 5 reservas, mira el lag de `cine-analitica-group` (≈5) en Kafka UI, vuelve a arrancar cine-backend y observa cómo baja a 0.
8. **Demo de retención/compactación:** `docker exec cine-kafka1 kafka-configs --bootstrap-server kafka1:9092 --describe --entity-type topics --entity-name cine.reservas.eventos`
9. Prueba de payload inválido (solo para mostrar el manejo de errores):
```
docker exec -i cine-kafka1 kafka-console-producer --bootstrap-server kafka1:9092 --topic cine.reservas.eventos
```
   escribe `esto no es json` + Enter + Ctrl+C → en los logs aparece "Mensaje Kafka descartado" y todo sigue funcionando.
10. Tests: `mvn test` dentro de `cine-core` y de `cine-backend`.

## Estado de prueba (honesto)
- Código escrito y revisado de forma estática (llaves/paréntesis balanceados). **NO compilado ni ejecutado**: mi entorno no tiene Maven/Java ni Docker.
  La compilación, `mvn test` y la prueba de punta a punta las haces tú con los pasos de arriba.
- Límites conocidos: la actualización de asientos puede duplicarse si un mensaje se reprocesa (entrega al-menos-una-vez);
  la analítica está en memoria (se reinicia con el servicio); el microservicio administrador de Kafka (pedido en la EP5) no está incluido.
