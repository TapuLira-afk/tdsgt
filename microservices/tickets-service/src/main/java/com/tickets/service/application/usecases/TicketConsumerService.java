package com.tickets.service.application.usecases;

import org.springframework.kafka.support.Acknowledgment;

import com.tickets.service.infraestructure.adapters.dto.in.KafkaResponseDto;

public interface TicketConsumerService {
    void onEvent(KafkaResponseDto event, Acknowledgment ack);
}
