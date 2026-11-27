package com.cine.benja.cine_backend.service;

import com.cine.benja.cine_backend.kafka.ReservaEventoDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Analítica en línea: cuenta reservas creadas y canceladas, en total y por función (en memoria). */
@Service
public class AnaliticaReservasService {
    private static final Logger log = LoggerFactory.getLogger(AnaliticaReservasService.class);

    private final AtomicLong creadas = new AtomicLong();
    private final AtomicLong canceladas = new AtomicLong();
    private final Map<Long, AtomicLong> netoPorFuncion = new ConcurrentHashMap<>();

    public void registrar(ReservaEventoDto evento) {
        if (evento == null || evento.tipo() == null || evento.funcionId() == null) {
            throw new IllegalArgumentException("Evento de reserva incompleto: faltan tipo o funcionId");
        }
        long delta;
        if ("RESERVA_CREADA".equals(evento.tipo())) {
            creadas.incrementAndGet();
            delta = 1;
        } else if ("RESERVA_CANCELADA".equals(evento.tipo())) {
            canceladas.incrementAndGet();
            delta = -1;
        } else {
            throw new IllegalArgumentException("Tipo de evento desconocido: " + evento.tipo());
        }
        long neto = netoPorFuncion.computeIfAbsent(evento.funcionId(), k -> new AtomicLong()).addAndGet(delta);
        log.info("ANALITICA total creadas={} canceladas={} | función {} reservas netas={}",
                creadas.get(), canceladas.get(), evento.funcionId(), neto);
    }

    public long getCreadas() { return creadas.get(); }
    public long getCanceladas() { return canceladas.get(); }
}
