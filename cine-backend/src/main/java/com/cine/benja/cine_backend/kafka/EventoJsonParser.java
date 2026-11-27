package com.cine.benja.cine_backend.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/** Convierte el texto JSON del mensaje en un DTO. Un payload inválido lanza IllegalArgumentException (no se reintenta). */
@Component
public class EventoJsonParser {
    private final ObjectMapper objectMapper;

    public EventoJsonParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public <T> T leer(String json, Class<T> tipo) {
        try {
            T valor = objectMapper.readValue(json, tipo);
            if (valor == null) {
                throw new IllegalArgumentException("Payload vacío");
            }
            return valor;
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Payload inválido en Kafka: " + json, ex);
        }
    }
}
