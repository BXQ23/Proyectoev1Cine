package com.cine.benja.cine_core.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Evento Kafka del tópico cine.funciones.ocupacion (tópico compactado, clave = funcionId).
 * Representa el ÚLTIMO estado de ocupación de una función.
 *
 * funcionId           -> clave del estado (con compactación queda solo el último valor por función).
 * pelicula            -> dato legible para alertas y analítica sin consultar la BD.
 * asientosDisponibles -> estado resultante después de aplicar el evento de reserva.
 * causa               -> tipo del evento de reserva que provocó el cambio.
 * eventoOrigenId      -> eventId del evento de reserva que lo originó (trazabilidad).
 * occurredAt          -> momento en que se calculó el nuevo estado (ISO-8601).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OcupacionFuncionDto(
        Long funcionId,
        String pelicula,
        Integer asientosDisponibles,
        String causa,
        String eventoOrigenId,
        String occurredAt) {
}
