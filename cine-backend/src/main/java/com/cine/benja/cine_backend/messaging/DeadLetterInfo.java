package com.cine.benja.cine_backend.messaging;

import org.springframework.amqp.core.Message;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** Extrae de un mensaje en DLQ la cola de origen y el motivo (cabecera x-death que agrega RabbitMQ). */
final class DeadLetterInfo {
    private DeadLetterInfo() { }

    static String cuerpo(Message message) {
        return new String(message.getBody(), StandardCharsets.UTF_8);
    }

    static String resumen(Message message) {
        Object header = message.getMessageProperties().getHeaders().get("x-death");
        if (header instanceof List<?> muertes && !muertes.isEmpty() && muertes.get(0) instanceof Map<?, ?> primera) {
            return "colaOrigen=" + primera.get("queue") + " motivo=" + primera.get("reason") + " veces=" + primera.get("count");
        }
        return "colaOrigen=desconocida (sin cabecera x-death)";
    }
}
