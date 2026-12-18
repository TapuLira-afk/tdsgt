package com.tickets.service.application.usecases;

import org.springframework.kafka.support.Acknowledgment;

import com.trazabilidad.common.dto.KafkaResponseDto;

public interface TicketConsumerService {
    void onEvent(KafkaResponseDto event, Acknowledgment ack);

}
