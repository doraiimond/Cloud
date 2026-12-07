package com.CloudNative.spring.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class DlqConsumer {
    private static final Logger log = LoggerFactory.getLogger(DlqConsumer.class);

    @RabbitListener(queues = {"q.eventos.dlq", "q.notificaciones.dlq"})
    public void registrarMensajeRechazado(Message message) {
        String cuerpo = new String(message.getBody(), StandardCharsets.UTF_8);
        Object razon = message.getMessageProperties().getHeaders().get("x-first-death-reason");
        String colaOrigen = message.getMessageProperties().getReceivedRoutingKey();
        log.error("[DLQ-AUDITORIA] Mensaje no entregado capturado. Origen={} | Razón={} | Payload={}",
                  colaOrigen, razon, cuerpo);
    }
}