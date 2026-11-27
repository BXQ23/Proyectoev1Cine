package com.cine.benja.cine_backend.service;

import com.cine.benja.cine_backend.kafka.EventoJsonParser;
import com.cine.benja.cine_backend.kafka.OcupacionFuncionDto;
import com.cine.benja.cine_backend.kafka.ReservaEventoDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KafkaServicesTest {

    private final EventoJsonParser parser = new EventoJsonParser(new ObjectMapper());

    @Test
    void parser_leeEventoValidoEIgnoraCamposNuevos() {
        String json = "{\"eventId\":\"e1\",\"tipo\":\"RESERVA_CREADA\",\"funcionId\":1,\"campoNuevo\":\"x\"}";
        ReservaEventoDto e = parser.leer(json, ReservaEventoDto.class);
        assertEquals("RESERVA_CREADA", e.tipo());
        assertEquals(1L, e.funcionId());
    }

    @Test
    void parser_payloadRotoLanzaIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> parser.leer("no es json", ReservaEventoDto.class));
    }

    @Test
    void analitica_cuentaCreadasYCanceladas() {
        AnaliticaReservasService s = new AnaliticaReservasService();
        s.registrar(new ReservaEventoDto("1", "RESERVA_CREADA", 1, 1L, 1L, "a@b.cl", "A1", null));
        s.registrar(new ReservaEventoDto("2", "RESERVA_CREADA", 1, 2L, 1L, "a@b.cl", "A2", null));
        s.registrar(new ReservaEventoDto("3", "RESERVA_CANCELADA", 1, 1L, 1L, "a@b.cl", "A1", null));
        assertEquals(2, s.getCreadas());
        assertEquals(1, s.getCanceladas());
    }

    @Test
    void analitica_eventoIncompletoLanzaIllegalArgument() {
        AnaliticaReservasService s = new AnaliticaReservasService();
        assertThrows(IllegalArgumentException.class,
                () -> s.registrar(new ReservaEventoDto("1", null, 1, 1L, null, null, null, null)));
    }

    @Test
    void alerta_seEmiteSoloBajoElUmbral() {
        AlertaOcupacionService s = new AlertaOcupacionService(5);
        assertTrue(s.evaluar(new OcupacionFuncionDto(1L, "Dune", 5, "RESERVA_CREADA", "e1", null)));
        assertFalse(s.evaluar(new OcupacionFuncionDto(1L, "Dune", 6, "RESERVA_CANCELADA", "e2", null)));
    }
}
