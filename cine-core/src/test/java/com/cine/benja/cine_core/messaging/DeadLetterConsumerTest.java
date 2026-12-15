package com.cine.benja.cine_core.messaging;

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

    @Test
    void confirmaElMensajeDeLaDlqDeAuditoria() throws Exception {
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(3L);
        props.setHeader("x-death", List.of(Map.of("queue", "cine.auditoria.queue", "reason", "rejected", "count", 2L)));
        Message message = new Message("{}".getBytes(StandardCharsets.UTF_8), props);
        Channel channel = mock(Channel.class);

        new DeadLetterConsumer().auditoria(message, channel);

        verify(channel).basicAck(3L, false);
        assertTrue(DeadLetterInfo.resumen(message).contains("cine.auditoria.queue"));
    }
}
