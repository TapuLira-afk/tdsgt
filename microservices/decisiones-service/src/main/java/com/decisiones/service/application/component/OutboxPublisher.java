package com.decisiones.service.application.component;

import java.time.Instant;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.decisiones.service.application.usecases.DecisionProducer;
import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.domain.valueobject.OutboxStatus;
import com.decisiones.service.infrastructure.repository.OutboxRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * Publica periódicamente los eventos pendientes del outbox.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    private static final int BATCH_SIZE = 100;
    private static final int MAX_RETRIES = 5;

    private final OutboxRepository outboxRepository;
    private final OutboxUpdateRepository outboxUpdateRepository;
    private final DecisionProducer decisionProducer;

    @Scheduled(fixedDelayString = "${outbox.publisher.delay:1000}")
    public void publicarPendientes() {
        outboxRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING)
                .concatMap(this::publicar)
                .subscribe(
                        null,
                        error -> log.error("Error en el publicador del outbox: {}", error.getMessage(), error));
    }

    private Mono<Void> publicar(OutboxEvent event) {
        return decisionProducer.publicar(event)
                .then(outboxUpdateRepository.markAsPublished(event.getId(), Instant.now()))
                .doOnNext(actualizado -> {
                    if (Boolean.FALSE.equals(actualizado)) {
                        log.debug("El outbox {} ya estaba publicado", event.getId());
                    }
                })
                .onErrorResume(error -> {
                    log.warn("Fallo publicando el outbox {}: {}", event.getId(), error.getMessage());
                    return outboxUpdateRepository.registerFailure(event.getId(), error.getMessage(), MAX_RETRIES);
                })
                .then();
    }
}
