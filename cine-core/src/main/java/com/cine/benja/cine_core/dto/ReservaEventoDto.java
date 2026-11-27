package com.cine.benja.cine_core.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Evento Kafka del tópico cine.reservas.eventos (clave del mensaje = funcionId).
 *
 * eventId       -> identifica el evento de forma única (trazabilidad y posible deduplicación).
 * tipo          -> RESERVA_CREADA | RESERVA_CANCELADA; decide si se resta o se suma un asiento.
 * version       -> versión del esquema; permite evolucionar el evento sin romper consumidores.
 * reservaId     -> reserva afectada.
 * funcionId     -> función afectada; además es la clave de partición (ver docs/KAFKA_ETAPA3.md).
 * usuario       -> quién hizo la acción (auditoría / analítica).
 * asiento       -> asiento reservado o liberado.
 * occurredAt    -> momento real del hecho (ISO-8601), no el de procesamiento.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReservaEventoDto(
        String eventId,
        String tipo,
        Integer version,
        Long reservaId,
        Long funcionId,
        String usuario,
        String asiento,
        String occurredAt) {

    public static final String CREADA = "RESERVA_CREADA";
    public static final String CANCELADA = "RESERVA_CANCELADA";
}
