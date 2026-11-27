package com.cine.benja.cine_core.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Manejo de errores de los consumidores Kafka: 2 reintentos con 1 s de espera y luego se descarta
 * el mensaje registrándolo en logs, para que un mensaje defectuoso no bloquee la partición.
 * Los payloads inválidos (IllegalArgumentException / JSON roto) no se reintentan.
 * Spring Boot aplica automáticamente este bean a todos los @KafkaListener.
 */
@Configuration
public class KafkaErrorHandlingConfig {
    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlingConfig.class);

    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {
        DefaultErrorHandler handler = new DefaultErrorHandler(
                (registro, ex) -> log.error("Mensaje Kafka descartado tras reintentos topic={} partición={} offset={} valor={} causa={}",
                        registro.topic(), registro.partition(), registro.offset(), registro.value(), ex.getMessage()),
                new FixedBackOff(1000L, 2L));
        handler.addNotRetryableExceptions(IllegalArgumentException.class, JsonProcessingException.class);
        return handler;
    }
}
