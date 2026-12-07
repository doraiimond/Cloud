package com.CloudNative.spring.controller;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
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

    public RabbitController(
            AmqpAdmin amqpAdmin,
            @Value("${rabbitmq.management.url}") String url,
            @Value("${rabbitmq.management.username}") String username,
            @Value("${rabbitmq.management.password}") String password) {

        this.amqpAdmin = amqpAdmin;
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

        @PostMapping("/dinamico")
    public ResponseEntity<?> crearRecursosDinamicos(@RequestParam String categoria) {
        String cat = categoria.trim().toLowerCase().replaceAll("[^a-z0-9]+", "-");
        String exchangeName = "x.dinamico." + cat;
        String queueName = "q.dinamico." + cat;
        String routingKey = "evento." + cat + ".*";

        TopicExchange exchange = new TopicExchange(exchangeName, true, false);
        Queue queue = QueueBuilder.durable(queueName).quorum().build();
        Binding binding = BindingBuilder.bind(queue).to(exchange).with(routingKey);

        amqpAdmin.declareExchange(exchange);
        amqpAdmin.declareQueue(queue);
        amqpAdmin.declareBinding(binding);

        return ResponseEntity.ok(Map.of(
                "exchange", exchangeName,
                "queue", queueName,
                "routingKey", routingKey,
                "type", "quorum"
        ));
    }

    @DeleteMapping("/queues/{nombre}")
    public ResponseEntity<?> eliminarCola(@PathVariable String nombre) {
        boolean eliminada = amqpAdmin.deleteQueue(nombre);
        return ResponseEntity.ok(Map.of("queue", nombre, "deleted", eliminada));
    }

    @DeleteMapping("/exchanges/{nombre}")
    public ResponseEntity<?> eliminarExchange(@PathVariable String nombre) {
        boolean eliminado = amqpAdmin.deleteExchange(nombre);
        return ResponseEntity.ok(Map.of("exchange", nombre, "deleted", eliminado));
    }
}