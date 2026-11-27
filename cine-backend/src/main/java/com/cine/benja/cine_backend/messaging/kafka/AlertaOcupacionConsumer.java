package com.cine.benja.cine_backend.messaging.kafka;

import com.cine.benja.cine_backend.kafka.EventoJsonParser;
import com.cine.benja.cine_backend.kafka.OcupacionFuncionDto;
import com.cine.benja.cine_backend.service.AlertaOcupacionService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Grupo cine-alertas-group: reacciona a los cambios de ocupación publicados por cine-core. */
@Component
public class AlertaOcupacionConsumer {
    private static final Logger log = LoggerFactory.getLogger(AlertaOcupacionConsumer.class);
    private final EventoJsonParser parser;
    private final AlertaOcupacionService alertas;

    public AlertaOcupacionConsumer(EventoJsonParser parser, AlertaOcupacionService alertas) {
        this.parser = parser;
        this.alertas = alertas;
    }

    @KafkaListener(topics = "${app.kafka.topics.ocupacion}", groupId = "${app.kafka.groups.alertas}")
    public void consumir(ConsumerRecord<String, String> registro) {
        log.info("Kafka recibido topic={} partición={} offset={} key={}", registro.topic(),
                registro.partition(), registro.offset(), registro.key());
        alertas.evaluar(parser.leer(registro.value(), OcupacionFuncionDto.class));
    }
}
