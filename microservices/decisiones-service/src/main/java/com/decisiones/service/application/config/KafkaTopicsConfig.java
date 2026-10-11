package com.decisiones.service.application.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicsConfig {

    @Bean
    public NewTopic ticketsTopic() {
        return TopicBuilder.name("tickets.service")
                .partitions(3)
                .replicas(1)
                .build();
    }
}