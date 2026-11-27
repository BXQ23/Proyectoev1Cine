package com.cine.benja.cine_backend.service;

import com.cine.benja.cine_backend.kafka.OcupacionFuncionDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Genera una alerta en logs cuando a una función le quedan pocos asientos. */
@Service
public class AlertaOcupacionService {
    private static final Logger log = LoggerFactory.getLogger(AlertaOcupacionService.class);
    private final int umbral;

    public AlertaOcupacionService(@Value("${app.kafka.alerta.asientos-minimos:5}") int umbral) {
        this.umbral = umbral;
    }

    /** @return true si se emitió una alerta. */
    public boolean evaluar(OcupacionFuncionDto ocupacion) {
        if (ocupacion == null || ocupacion.funcionId() == null || ocupacion.asientosDisponibles() == null) {
            throw new IllegalArgumentException("Evento de ocupación incompleto");
        }
        if (ocupacion.asientosDisponibles() <= umbral) {
            log.warn("ALERTA función {} ({}) casi llena: quedan {} asientos", ocupacion.funcionId(),
                    ocupacion.pelicula(), ocupacion.asientosDisponibles());
            return true;
        }
        log.info("Ocupación función {} ({}): {} asientos disponibles", ocupacion.funcionId(),
                ocupacion.pelicula(), ocupacion.asientosDisponibles());
        return false;
    }
}
