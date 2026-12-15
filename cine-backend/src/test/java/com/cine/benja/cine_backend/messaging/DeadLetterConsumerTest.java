package com.cine.benja.cine_backend.messaging;

import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class DeadLetterConsumerTest {

    private Message mensaje(long tag, boolean conXDeath) {
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(tag);
        if (conXDeath) {
            props.setHeader("x-death", List.of(Map.of("queue", "cine.tickets.queue", "reason", "rejected", "count", 2L)));
        }
        return new Message("{\"mal\":true}".getBytes(StandardCharsets.UTF_8), props);
    }

    @Test
    void confirmaElMensajeDeLaDlqDeTickets() throws Exception {
        Channel channel = mock(Channel.class);
        new DeadLetterConsumer().tickets(mensaje(7L, true), channel);
        verify(channel).basicAck(7L, false);
    }

    @Test
    void confirmaElMensajeDeLaDlqDeNotificacionesAunSinXDeath() throws Exception {
        Channel channel = mock(Channel.class);
        new DeadLetterConsumer().notificaciones(mensaje(9L, false), channel);
        verify(channel).basicAck(9L, false);
    }

    @Test
    void elResumenIndicaColaDeOrigenYMotivo() {
        String resumen = DeadLetterInfo.resumen(mensaje(1L, true));
        assertTrue(resumen.contains("cine.tickets.queue"));
        assertTrue(resumen.contains("rejected"));
    }
}
