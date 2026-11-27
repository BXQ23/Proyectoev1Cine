package com.cine.benja.cine_backend.messaging.kafka;

import com.cine.benja.cine_backend.kafka.EventoJsonParser;
import com.cine.benja.cine_backend.kafka.ReservaEventoDto;
import com.cine.benja.cine_backend.service.AnaliticaReservasService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Grupo cine-analitica-group: recibe TODOS los eventos de reservas (grupo distinto al de cine-core). */
@Component
public class AnaliticaReservasConsumer {
    private static final Logger log = LoggerFactory.getLogger(AnaliticaReservasConsumer.class);
    private final EventoJsonParser parser;
    private final AnaliticaReservasService analitica;

    public AnaliticaReservasConsumer(EventoJsonParser parser, AnaliticaReservasService analitica) {
        this.parser = parser;
        this.analitica = analitica;
    }

    @KafkaListener(topics = "${app.kafka.topics.reservas}", groupId = "${app.kafka.groups.analitica}")
    public void consumir(ConsumerRecord<String, String> registro) {
        log.info("Kafka recibido topic={} partición={} offset={} key={}", registro.topic(),
                registro.partition(), registro.offset(), registro.key());
        analitica.registrar(parser.leer(registro.value(), ReservaEventoDto.class));
    }
}
