package com.CloudNative.spring.controller;

import com.CloudNative.spring.kafka.KafkaAdminService;
import com.CloudNative.spring.kafka.KafkaConsumerService;
import com.CloudNative.spring.kafka.KafkaProducerService;
import com.CloudNative.spring.kafka.KafkaTopics;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1/kafka")
public class KafkaController {
    private final KafkaAdminService admin;
    private final KafkaProducerService producer;
    private final KafkaConsumerService consumer;
    private final KafkaTopics topics;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public KafkaController(KafkaAdminService admin,
                           KafkaProducerService producer,
                           KafkaConsumerService consumer,
                           KafkaTopics topics,
                           KafkaTemplate<String, String> kafkaTemplate) {
        this.admin = admin;
        this.producer = producer;
        this.consumer = consumer;
        this.topics = topics;
        this.kafkaTemplate = kafkaTemplate;
    }

    @GetMapping("/monitor")
    public ResponseEntity<?> monitor() {
        try {
            return ResponseEntity.ok(Map.of(
                    "topics", admin.topics(),
                    "consumerGroups", admin.consumerGroups(),
                    "consumed", Map.of(
                            "events", consumer.eventsConsumed(),
                            "notifications", consumer.notificationsConsumed())
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("error", "No se pudo consultar Kafka", "detail", e.getClass().getSimpleName()));
        }
    }

    @GetMapping("/topics")
    public ResponseEntity<?> topics() {
        try { return ResponseEntity.ok(admin.topics()); }
        catch (Exception e) { return failure(e); }
    }

    @PostMapping("/topics")
    public ResponseEntity<?> createTopic(@RequestParam String name,
                                         @RequestParam(defaultValue = "3") int partitions,
                                         @RequestParam(defaultValue = "3") short replicationFactor) {
        try {
            admin.create(name, partitions, replicationFactor);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("created", name));
        } catch (Exception e) { return failure(e); }
    }

    @PostMapping("/topics/dinamico")
    public ResponseEntity<?> crearTopicoDinamico(@RequestParam String tipo) {
        try {
            String topico = admin.asegurarTopicoOCrearDinamico(tipo);
            return ResponseEntity.ok(Map.of(
                    "topic", topico,
                    "partitions", 3,
                    "replicationFactor", 3
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return failure(e);
        }
    }

    @PutMapping("/topics/{name}/retention")
    public ResponseEntity<?> retention(@PathVariable String name, @RequestParam long retentionMs) {
        try {
            admin.updateRetention(name, retentionMs);
            return ResponseEntity.ok(Map.of("updated", name, "retentionMs", retentionMs));
        } catch (Exception e) { return failure(e); }
    }

    @DeleteMapping("/topics/{name}")
    public ResponseEntity<?> deleteTopic(@PathVariable String name) {
        try {
            admin.delete(name);
            return ResponseEntity.noContent().build();
        } catch (Exception e) { return failure(e); }
    }

    @GetMapping("/consumer-groups")
    public ResponseEntity<?> consumerGroups() {
        try { return ResponseEntity.ok(admin.consumerGroups()); }
        catch (Exception e) { return failure(e); }
    }

    @PostMapping("/test")
    public ResponseEntity<?> publicarPrueba(@RequestBody(required = false) Map<String, Object> body) {
        int cantidad = 1;
        if (body != null && body.get("cantidad") != null) {
            cantidad = Math.min(100, Math.max(1, Integer.parseInt(body.get("cantidad").toString())));
        }
        try {
            for (int i = 1; i <= cantidad; i++) {
                String payload = String.format(
                        "{\"evento\":\"PRUEBA_FRONTEND\",\"indice\":%d,\"timestamp\":\"%s\"}",
                        i, Instant.now()
                );
                kafkaTemplate.send(topics.events(), "test-" + i, payload)
                        .get(5, TimeUnit.SECONDS);
            }
            return ResponseEntity.ok(Map.of(
                    "mensaje", "Se publicaron " + cantidad + " eventos en " + topics.events(),
                    "topic", topics.events()
            ));
        } catch (Exception e) {
            return failure(e);
        }
    }

    private ResponseEntity<?> failure(Exception e) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error", "Operación Kafka no disponible", "detail", e.getClass().getSimpleName()));
    }

    public record DemoRequest(String topic, int cantidad) {}
}