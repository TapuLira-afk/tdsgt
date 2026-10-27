package com.decisiones.service.application.config;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderOptions;

import java.util.Map;
@Configuration
public class ReactiveKafkaConfig {

    // ---------- KafkaSender<String, String> — para OutboxPublisher ----------
    @Bean
    SenderOptions<String, String> stringSenderOptions(KafkaProperties kafkaProperties) {
        Map<String, Object> props = kafkaProperties.buildProducerProperties();
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.RETRIES_CONFIG, Integer.MAX_VALUE);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                "org.apache.kafka.common.serialization.StringSerializer");
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                "org.apache.kafka.common.serialization.StringSerializer");
        return SenderOptions.create(props);
    }

    @Bean
    KafkaSender<String, String> kafkaSenderString(SenderOptions<String, String> stringSenderOptions) {
        return KafkaSender.create(stringSenderOptions);
    }

    // ---------- KafkaSender<String, Object> — para DecisionProducerImpl ----------
    @Bean
    SenderOptions<String, Object> objectSenderOptions(KafkaProperties kafkaProperties) {
        Map<String, Object> props = kafkaProperties.buildProducerProperties();
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.RETRIES_CONFIG, Integer.MAX_VALUE);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                "org.apache.kafka.common.serialization.StringSerializer");
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                "org.springframework.kafka.support.serializer.JsonSerializer");
        return SenderOptions.create(props);
    }

    @Bean
    KafkaSender<String, Object> kafkaSenderObject(SenderOptions<String, Object> objectSenderOptions) {
        return KafkaSender.create(objectSenderOptions);
    }
}