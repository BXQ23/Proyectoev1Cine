package com.cine.benja.cine_core.messaging.kafka;

import com.cine.benja.cine_core.dto.OcupacionFuncionDto;
import com.cine.benja.cine_core.dto.ReservaEventoDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * Productor Kafka de cine-core. Publica con clave = funcionId: todos los eventos de una misma
 * función caen en la misma partición y por lo tanto se procesan en orden.
 * Un fallo de Kafka NO rompe la respuesta HTTP: la reserva ya está guardada y el error queda en logs.
 */
@Service
public class ReservaKafkaProducer {
    private static final Logger log = LoggerFactory.getLogger(ReservaKafkaProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topicReservas;
    private final String topicOcupacion;

    public ReservaKafkaProducer(KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${app.kafka.topics.reservas}") String topicReservas,
            @Value("${app.kafka.topics.ocupacion}") String topicOcupacion) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicReservas = topicReservas;
        this.topicOcupacion = topicOcupacion;
    }

    public void publicarReserva(String tipo, Long reservaId, Long funcionId, String usuario, String asiento) {
        if (funcionId == null) {
            log.warn("Evento Kafka {} omitido: la reserva {} no tiene función asociada", tipo, reservaId);
            return;
        }
        ReservaEventoDto evento = new ReservaEventoDto(UUID.randomUUID().toString(), tipo, 1,
                reservaId, funcionId, usuario, asiento, Instant.now().toString());
        enviar(topicReservas, String.valueOf(funcionId), evento);
    }

    public void publicarOcupacion(OcupacionFuncionDto ocupacion) {
        enviar(topicOcupacion, String.valueOf(ocupacion.funcionId()), ocupacion);
    }

    private void enviar(String topic, String key, Object value) {
        try {
            kafkaTemplate.send(topic, key, value).whenComplete((resultado, error) -> {
                if (error != null) {
                    log.error("No se pudo publicar en Kafka topic={} key={}: {}", topic, key, error.getMessage());
                } else {
                    log.info("Evento Kafka publicado topic={} key={} partición={} offset={}", topic, key,
                            resultado.getRecordMetadata().partition(), resultado.getRecordMetadata().offset());
                }
            });
        } catch (Exception ex) {
            log.error("Error enviando a Kafka topic={} key={}: {}", topic, key, ex.getMessage());
        }
    }
}
