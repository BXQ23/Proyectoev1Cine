package com.cine.benja.cine_core.messaging;

import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Lee la DLQ de auditoría y deja registro en el log de cada mensaje no entregado.
 * Se desactiva con APP_DLQ_LISTENER_ENABLED=false para dejar los mensajes visibles en el panel de RabbitMQ.
 */
@Component
@ConditionalOnProperty(name = "app.rabbitmq.dlq.listener.enabled", havingValue = "true", matchIfMissing = true)
public class DeadLetterConsumer {
    private static final Logger log = LoggerFactory.getLogger(DeadLetterConsumer.class);

    @RabbitListener(queues = "${app.rabbitmq.dlq.audit}",
            containerFactory = "manualAckListenerContainerFactory")
    public void auditoria(Message message, Channel channel) throws IOException {
        long tag = message.getMessageProperties().getDeliveryTag();
        try {
            log.error("DLQ auditoria: mensaje no entregado. {} cuerpo={}",
                    DeadLetterInfo.resumen(message), DeadLetterInfo.cuerpo(message));
        } finally {
            channel.basicAck(tag, false);
        }
    }
}
