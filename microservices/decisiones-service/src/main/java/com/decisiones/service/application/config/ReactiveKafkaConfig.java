package com.decisiones.service.application.config;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderOptions;

/**
 * Sender reactivo para publicar los payloads JSON crudos del outbox.
 */
@Configuration
public class ReactiveKafkaConfig {

    @Bean
    SenderOptions<String, String> stringSenderOptions(KafkaProperties kafkaProperties) {
        var props = kafkaProperties.buildProducerProperties();
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.RETRIES_CONFIG, Integer.MAX_VALUE);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                "org.apache.kafka.common.serialization.StringSerializer");
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                "org.apache.kafka.common.serialization.StringSerializer");
        return SenderOptions.create(props);
    }

    @Bean
    KafkaSender<String, String> kafkaSender(SenderOptions<String, String> stringSenderOptions) {
        return KafkaSender.create(stringSenderOptions);
    }
}
