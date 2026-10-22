package com.decisiones.service.application.usecases;

import org.springframework.kafka.support.Acknowledgment;

import com.trazabilidad.common.dto.KafkaResponseDto;

public interface DecisionConsumer {
    void onEvent(KafkaResponseDto event, Acknowledgment ack);
}
