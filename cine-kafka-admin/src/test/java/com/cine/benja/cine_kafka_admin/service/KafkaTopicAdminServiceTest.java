package com.cine.benja.cine_kafka_admin.service;

import org.apache.kafka.clients.admin.AdminClient;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class KafkaTopicAdminServiceTest {
    private final AdminClient admin = mock(AdminClient.class);
    private final KafkaTopicAdminService service =
        new KafkaTopicAdminService(admin, "cine.reservas.eventos, cine.funciones.ocupacion", 1000);

    @Test
    void noEliminaTopicosProtegidos() {
        assertThrows(ProtectedTopicException.class, () -> service.delete("cine.reservas.eventos"));
        verifyNoInteractions(admin);
    }

    @Test
    void noCambiaParticionesDeTopicosProtegidos() {
        assertThrows(ProtectedTopicException.class, () -> service.setPartitions("cine.funciones.ocupacion", 6));
        verifyNoInteractions(admin);
    }

    @Test
    void noOperaSobreTopicosInternos() {
        assertThrows(IllegalArgumentException.class, () -> service.delete("__consumer_offsets"));
        assertThrows(IllegalArgumentException.class, () -> service.create("__interno", 3, 3, null));
        verifyNoInteractions(admin);
    }
}
