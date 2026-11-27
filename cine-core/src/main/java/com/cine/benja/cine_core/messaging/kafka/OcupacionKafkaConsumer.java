package com.cine.benja.cine_core.messaging.kafka;

import com.cine.benja.cine_core.dto.ReservaEventoDto;
import com.cine.benja.cine_core.service.OcupacionService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumidor del grupo cine-ocupacion-group (3 hilos = 3 miembros, uno por partición).
 * Solo traduce el mensaje; la lógica de negocio está en OcupacionService.
 * Tras actualizar la función publica el nuevo estado en cine.funciones.ocupacion.
 */
@Component
public class OcupacionKafkaConsumer {
    private static final Logger log = LoggerFactory.getLogger(OcupacionKafkaConsumer.class);

    private final ObjectMapper objectMapper;
    private final OcupacionService ocupacionService;
    private final ReservaKafkaProducer producer;

    public OcupacionKafkaConsumer(ObjectMapper objectMapper, OcupacionService ocupacionService,
            ReservaKafkaProducer producer) {
        this.objectMapper = objectMapper;
        this.ocupacionService = ocupacionService;
        this.producer = producer;
    }

    @KafkaListener(topics = "${app.kafka.topics.reservas}",
            groupId = "${app.kafka.groups.ocupacion}",
            concurrency = "${app.kafka.consumer.concurrency:3}")
    public void consumir(ConsumerRecord<String, String> registro) {
        log.info("Kafka recibido topic={} partición={} offset={} key={}", registro.topic(),
                registro.partition(), registro.offset(), registro.key());
        ReservaEventoDto evento = leer(registro.value());
        ocupacionService.aplicar(evento).ifPresent(producer::publicarOcupacion);
    }

    private ReservaEventoDto leer(String json) {
        try {
            ReservaEventoDto evento = objectMapper.readValue(json, ReservaEventoDto.class);
            if (evento == null) {
                throw new IllegalArgumentException("Payload vacío");
            }
            return evento;
        } catch (JsonProcessingException | NullPointerException ex) {
            // IllegalArgumentException = no se reintenta (ver KafkaErrorHandlingConfig)
            throw new IllegalArgumentException("Payload inválido en Kafka: " + json, ex);
        }
    }
}
