package com.CloudNative.spring.kafka;

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    /** Historial del sistema: se conserva 7 dias. */
    @Bean
    NewTopic eventsTopic(
            KafkaTopics topics,
            @Value("${app.kafka.partitions:3}") int partitions,
            @Value("${app.kafka.replication-factor:3}") short replicationFactor,
            @Value("${app.kafka.min-insync-replicas:2}") int minInsyncReplicas,
            @Value("${app.kafka.events-retention-ms:604800000}") long retentionMs,
            @Value("${app.kafka.events-cleanup-policy:delete}") String cleanupPolicy) {
        return TopicBuilder.name(topics.events())
                .partitions(partitions)
                .replicas(replicationFactor)
                .config(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(retentionMs))
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, cleanupPolicy)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(minInsyncReplicas))
                .build();
    }

    /** Avisos transitorios: se conservan 1 dia. */
    @Bean
    NewTopic notificationsTopic(
            KafkaTopics topics,
            @Value("${app.kafka.partitions:3}") int partitions,
            @Value("${app.kafka.replication-factor:3}") short replicationFactor,
            @Value("${app.kafka.min-insync-replicas:2}") int minInsyncReplicas,
            @Value("${app.kafka.notifications-retention-ms:86400000}") long retentionMs,
            @Value("${app.kafka.notifications-cleanup-policy:delete}") String cleanupPolicy) {
        return TopicBuilder.name(topics.notifications())
                .partitions(partitions)
                .replicas(replicationFactor)
                .config(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(retentionMs))
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, cleanupPolicy)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(minInsyncReplicas))
                .build();
    }

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }
}
