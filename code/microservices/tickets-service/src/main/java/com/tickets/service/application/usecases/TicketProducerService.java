package com.tickets.service.application.usecases;

import com.trazabilidad.common.dto.KafkaResponseDto;

public interface TicketProducerService {
    void sendTicketEvent(KafkaResponseDto event);

    void sendTicketEventJson(String key, String payload);
}
