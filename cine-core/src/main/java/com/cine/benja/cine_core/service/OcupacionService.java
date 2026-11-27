package com.cine.benja.cine_core.service;

import com.cine.benja.cine_core.dto.OcupacionFuncionDto;
import com.cine.benja.cine_core.dto.ReservaEventoDto;
import com.cine.benja.cine_core.model.Funcion;
import com.cine.benja.cine_core.repository.FuncionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/** Lógica de negocio pura (sin Kafka): actualiza los asientos disponibles según el evento de reserva. */
@Service
public class OcupacionService {
    private static final Logger log = LoggerFactory.getLogger(OcupacionService.class);
    private final FuncionRepository funcionRepository;

    public OcupacionService(FuncionRepository funcionRepository) {
        this.funcionRepository = funcionRepository;
    }

    @Transactional
    public Optional<OcupacionFuncionDto> aplicar(ReservaEventoDto evento) {
        if (evento == null || evento.funcionId() == null || evento.tipo() == null) {
            throw new IllegalArgumentException("Evento de reserva incompleto: faltan tipo o funcionId");
        }
        int delta;
        if (ReservaEventoDto.CREADA.equals(evento.tipo())) {
            delta = -1;
        } else if (ReservaEventoDto.CANCELADA.equals(evento.tipo())) {
            delta = 1;
        } else {
            throw new IllegalArgumentException("Tipo de evento desconocido: " + evento.tipo());
        }

        Funcion funcion = funcionRepository.findById(evento.funcionId()).orElse(null);
        if (funcion == null) {
            log.warn("Evento {} ignorado: la función {} no existe", evento.eventId(), evento.funcionId());
            return Optional.empty();
        }

        int actual = funcion.getAsientosDisponibles() == null ? 0 : funcion.getAsientosDisponibles();
        int nuevo = Math.max(0, actual + delta); // nunca negativo
        funcion.setAsientosDisponibles(nuevo);
        funcionRepository.save(funcion);
        log.info("Ocupación actualizada: función={} {} -> {} asientos disponibles", funcion.getId(), actual, nuevo);

        return Optional.of(new OcupacionFuncionDto(funcion.getId(), funcion.getPelicula(), nuevo,
                evento.tipo(), evento.eventId(), Instant.now().toString()));
    }
}
