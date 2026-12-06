package com.CloudNative.spring.Service;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class DlqConsumer {

    private final List> historialDlq = new CopyOnWriteArrayList<>();

    @RabbitListener(queues = "q.eventos.dlq")
    public void consumirEventosDlq(Message message) {
        registrarMensajeDlq("q.eventos.dlq", message);
    }

    @RabbitListener(queues = "q.notificaciones.dlq")
    public void consumirNotificacionesDlq(Message message) {
        registrarMensajeDlq("q.notificaciones.dlq", message);
    }

    private void registrarMensajeDlq(String colaDlq, Message message) {
        String cuerpo = new String(message.getBody(), StandardCharsets.UTF_8);
        Object xDeath = message.getMessageProperties().getHeaders().get("x-death");

        System.err.println("[DLQ LOG] Mensaje capturado en " + colaDlq
                + " | Payload: " + cuerpo
                + " | x-death: " + xDeath);

        historialDlq.add(Map.of(
                "fecha", LocalDateTime.now().toString(),
                "colaDlq", colaDlq,
                "payload", cuerpo,
                "detalleFallo", xDeath != null ? xDeath.toString() : "Rechazado / Enrutado a DLX"
        ));
    }

    public List> obtenerHistorial() {
        return historialDlq;
    }
}