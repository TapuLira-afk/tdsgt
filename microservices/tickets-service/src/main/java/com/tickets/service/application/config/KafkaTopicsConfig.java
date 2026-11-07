package com.tickets.service.application.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicsConfig {

    @Bean
    public NewTopic ticketsEventsTopic() {
        return TopicBuilder.name("tickets.events")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic decisionEventsTopic() {
        return TopicBuilder.name("decision.events")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
