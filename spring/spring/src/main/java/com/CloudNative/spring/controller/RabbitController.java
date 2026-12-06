package com.CloudNative.spring.controller;

import com.CloudNative.spring.Service.DlqConsumer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/api/v1/rabbitmq")
public class RabbitController {

    private final RestClient rabbitClient;
    private final AmqpAdmin amqpAdmin;
    private final RabbitTemplate rabbitTemplate;
    private final TopicExchange xEventos;
    private final DlqConsumer dlqConsumer;

    public RabbitController(
            @Value("${rabbitmq.management.url}") String url,
            @Value("${rabbitmq.management.username}") String username,
            @Value("${rabbitmq.management.password}") String password,
            AmqpAdmin amqpAdmin,
            RabbitTemplate rabbitTemplate,
            TopicExchange xEventos,
            DlqConsumer dlqConsumer) {

        this.amqpAdmin = amqpAdmin;
        this.rabbitTemplate = rabbitTemplate;
        this.xEventos = xEventos;
        this.dlqConsumer = dlqConsumer;

        String credentials = username + ":" + password;
        String basicAuth = Base64.getEncoder().encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8)
        );

        this.rabbitClient = RestClient.builder()
                .baseUrl(url)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Basic " + basicAuth)
                .build();
    }

    @GetMapping("/monitor")
    public ResponseEntity<?> monitor() {
        try {
            Object nodes = rabbitClient.get().uri("/api/nodes").retrieve().body(Object.class);
            Object queues = rabbitClient.get().uri("/api/queues").retrieve().body(Object.class);
            Object exchanges = rabbitClient.get().uri("/api/exchanges").retrieve().body(Object.class);
            Object bindings = rabbitClient.get().uri("/api/bindings").retrieve().body(Object.class);

            return ResponseEntity.ok(Map.of(
                    "nodes", nodes,
                    "queues", queues,
                    "exchanges", exchanges,
                    "bindings", bindings
            ));
        } catch (Exception e) {
            return ResponseEntity.status(502).body(Map.of(
                    "error", "No se pudo consultar RabbitMQ Management"
            ));
        }
    }

    @PostMapping("/queues")
    public ResponseEntity<?> crearColaDinamica(@RequestBody Map<String, String> body) {
        String nombreCola = body.get("nombre");
        String routingKey = body.getOrDefault("routingKey", "evento.dinamico");

        if (nombreCola == null || nombreCola.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "El campo 'nombre' es obligatorio"));
        }

        Queue nuevaCola = QueueBuilder
                .durable(nombreCola)
                .quorum()
                .deadLetterExchange("x.dlx")
                .deadLetterRoutingKey("dlq.eventos")
                .build();

        Binding binding = BindingBuilder
                .bind(nuevaCola)
                .to(xEventos)
                .with(routingKey);

        amqpAdmin.declareQueue(nuevaCola);
        amqpAdmin.declareBinding(binding);

        return ResponseEntity.ok(Map.of(
                "mensaje", "Cola Quorum creada y enlazada dinámicamente",
                "cola", nombreCola,
                "exchange", "x.eventos",
                "routingKey", routingKey,
                "dlx", "x.dlx"
        ));
    }

    @PostMapping("/dlq/simular-fallo")
    public ResponseEntity<?> simularFalloDlq() {
        Long idInexistente = -999L;
        rabbitTemplate.convertAndSend("x.eventos", "evento.procesamiento", idInexistente);

        return ResponseEntity.ok(Map.of(
                "mensaje", "Evento con ID inexistente enviado; será rechazado y enrutado a q.eventos.dlq",
                "eventoIdEnviado", idInexistente,
                "dlqDestino", "q.eventos.dlq"
        ));
    }

    @GetMapping("/dlq/logs")
    public ResponseEntity<?> obtenerLogsDlq() {
        return ResponseEntity.ok(dlqConsumer.obtenerHistorial());
    }
}