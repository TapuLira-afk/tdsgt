package com.tickets.service.application.usecases;

import com.tickets.service.infraestructure.adapters.dto.in.KafkaResponseDto;

public interface TicketProducerService {
    void sendTicketEvent(KafkaResponseDto event);

    void sendTicketEventJson(String key, String payload);
}
