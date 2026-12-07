package com.CloudNative.spring.kafka;

import com.CloudNative.spring.kafka.dto.KafkaEventDto;
import com.CloudNative.spring.kafka.dto.KafkaNotificationDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class KafkaConsumerService {
    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerService.class);

    private final ObjectMapper mapper;
    private final KafkaProducerService producer;
    private final AtomicLong eventsConsumed = new AtomicLong();
    private final AtomicLong notificationsConsumed = new AtomicLong();
    private final Map<String, List<Instant>> ventanaConsultas = new ConcurrentHashMap<>();

    public KafkaConsumerService(ObjectMapper mapper, KafkaProducerService producer) {
        this.mapper = mapper;
        this.producer = producer;
    }

    @KafkaListener(topics = "${app.kafka.events-topic}", groupId = "cloud-events-consumer")
    public void consumeEvent(String payload) {
        try {
            KafkaEventDto event = mapper.readValue(payload, KafkaEventDto.class);
            event.validate();
            eventsConsumed.incrementAndGet();
            log.info("Kafka event consumed eventId={} tipo={} operation={}",
                    event.eventId(), event.tipoEvento(), event.operacion());

            if ("USUARIO_CONSULTADO".equalsIgnoreCase(event.tipoEvento())
                    || "USERS_QUERIED".equalsIgnoreCase(event.tipoEvento())) {
                evaluarAnomaliaConsultas(event);
            }
        } catch (Exception e) {
            log.warn("Mensaje de falla o formato inválido descartado en events: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "${app.kafka.notifications-topic}", groupId = "cloud-notifications-consumer")
    public void consumeNotification(String payload) {
        try {
            mapper.readValue(payload, KafkaNotificationDto.class);
            notificationsConsumed.incrementAndGet();
            log.info("Kafka notification consumed: {}", payload);
        } catch (Exception e) {
            log.warn("Notificación inválida descartada: {}", e.getMessage());
        }
    }

    private void evaluarAnomaliaConsultas(KafkaEventDto event) {
        String operador = extraerOperador(event.detalle());
        Instant ahora = Instant.now();
        Instant haceUnMinuto = ahora.minus(60, ChronoUnit.SECONDS);

        List<Instant> historial = ventanaConsultas.computeIfAbsent(
                operador, k -> Collections.synchronizedList(new ArrayList<>()));

        synchronized (historial) {
            historial.removeIf(t -> t.isBefore(haceUnMinuto));
            historial.add(ahora);

            if (historial.size() > 5) {
                String msg = "Alerta de seguridad: consulta masiva de usuarios detectada ("
                        + historial.size() + " consultas/min)";
                log.warn("[ANOMALIA-DETECTADA] operador={} detalle={}", operador, msg);

                KafkaNotificationDto alerta = new KafkaNotificationDto(
                        UUID.randomUUID().toString(),
                        "SEGURIDAD_ALTA",
                        operador,
                        msg,
                        ahora
                );
                producer.publishNotification(alerta);
            }
        }
    }

    private String extraerOperador(String detalle) {
        if (detalle != null && detalle.startsWith("Operador:")) {
            int fin = detalle.indexOf('|');
            return (fin > 0 ? detalle.substring(9, fin) : detalle.substring(9)).trim();
        }
        return "operador-web";
    }

    public long eventsConsumed() { return eventsConsumed.get(); }
    public long notificationsConsumed() { return notificationsConsumed.get(); }
}