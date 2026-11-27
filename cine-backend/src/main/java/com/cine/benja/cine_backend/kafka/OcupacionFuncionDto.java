package com.cine.benja.cine_backend.kafka;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Copia local del evento de cine.funciones.ocupacion (último estado de ocupación por función). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OcupacionFuncionDto(Long funcionId, String pelicula, Integer asientosDisponibles,
                                  String causa, String eventoOrigenId, String occurredAt) {
}
