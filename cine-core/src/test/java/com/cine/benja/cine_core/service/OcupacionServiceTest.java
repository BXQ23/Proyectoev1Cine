package com.cine.benja.cine_core.service;

import com.cine.benja.cine_core.dto.OcupacionFuncionDto;
import com.cine.benja.cine_core.dto.ReservaEventoDto;
import com.cine.benja.cine_core.model.Funcion;
import com.cine.benja.cine_core.repository.FuncionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OcupacionServiceTest {

    @Mock
    private FuncionRepository funcionRepository;

    private Funcion funcion(int asientos) {
        Funcion f = new Funcion();
        f.setId(1L);
        f.setPelicula("Dune");
        f.setAsientosDisponibles(asientos);
        return f;
    }

    private ReservaEventoDto evento(String tipo, Long funcionId) {
        return new ReservaEventoDto("evt-1", tipo, 1, 10L, funcionId, "a@b.cl", "A1", "2026-01-01T00:00:00Z");
    }

    @Test
    void reservaCreada_restaUnAsiento() {
        when(funcionRepository.findById(1L)).thenReturn(Optional.of(funcion(40)));
        OcupacionFuncionDto r = new OcupacionService(funcionRepository).aplicar(evento("RESERVA_CREADA", 1L)).orElseThrow();
        assertEquals(39, r.asientosDisponibles());
    }

    @Test
    void reservaCancelada_sumaUnAsiento() {
        when(funcionRepository.findById(1L)).thenReturn(Optional.of(funcion(40)));
        OcupacionFuncionDto r = new OcupacionService(funcionRepository).aplicar(evento("RESERVA_CANCELADA", 1L)).orElseThrow();
        assertEquals(41, r.asientosDisponibles());
    }

    @Test
    void sinAsientos_nuncaQuedaNegativo() {
        when(funcionRepository.findById(1L)).thenReturn(Optional.of(funcion(0)));
        OcupacionFuncionDto r = new OcupacionService(funcionRepository).aplicar(evento("RESERVA_CREADA", 1L)).orElseThrow();
        assertEquals(0, r.asientosDisponibles());
    }

    @Test
    void funcionInexistente_devuelveVacio() {
        when(funcionRepository.findById(99L)).thenReturn(Optional.empty());
        assertTrue(new OcupacionService(funcionRepository).aplicar(evento("RESERVA_CREADA", 99L)).isEmpty());
    }

    @Test
    void tipoDesconocido_lanzaIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> new OcupacionService(funcionRepository).aplicar(evento("OTRA_COSA", 1L)));
    }
}
