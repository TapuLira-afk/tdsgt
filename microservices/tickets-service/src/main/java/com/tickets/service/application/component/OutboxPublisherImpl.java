package com.tickets.service.application.component;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.tickets.service.application.usecases.OutboxPublisher;
import com.tickets.service.application.usecases.TicketProducerService;
import com.tickets.service.infraestructure.repository.OutboxEventRepository;
import com.tickets.service.model.OutboxEvent;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisherImpl implements OutboxPublisher {

    private final OutboxEventRepository outboxRepository;
    private final TicketProducerService producer;

    @Scheduled(fixedDelayString = "${outbox.publisher.delay:2000}")
    @Transactional
    public void publicarPendientes() {
        List<OutboxEvent> pendientes = outboxRepository.lockPendientes(100);
        if (pendientes.isEmpty())
            return;

        for (OutboxEvent evento : pendientes) {
            try {
                producer.sendTicketEventJson(
                        String.valueOf(evento.getAggregateId()),
                        evento.getPayload());
                evento.marcarPublicado();
            } catch (Exception e) {
                log.error("Error publicando evento {}: {}", evento.getId(), e.getMessage());
                evento.marcarError(e.getMessage());
            }
        }
    }
}