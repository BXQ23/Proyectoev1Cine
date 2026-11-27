package com.cine.benja.cine_backend.kafka;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Copia local del evento de cine.reservas.eventos (cada microservicio tiene su propio DTO; ignora campos nuevos). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReservaEventoDto(String eventId, String tipo, Integer version, Long reservaId,
                               Long funcionId, String usuario, String asiento, String occurredAt) {
}
