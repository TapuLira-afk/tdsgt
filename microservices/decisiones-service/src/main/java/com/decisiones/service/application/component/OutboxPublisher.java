package com.decisiones.service.application.component;

import java.time.Instant;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.graphql.codegen.OutboxStatusTO;
import com.decisiones.service.infrastructure.repository.OutboxRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderRecord;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private static final int BATCH_SIZE = 100;
    private static final int MAX_RETRIES = 5;

    private final OutboxRepository outboxRepository;
    private final OutboxUpdateRepository outboxUpdate;
    private final KafkaSender<String, String> sender;

    @Scheduled(fixedDelayString = "${outbox.publisher.delay:1000}")
    public void publicarPendientes() {
        outboxRepository
                .findByStatusOrderByCreatedAtAsc(
                        OutboxStatusTO.PENDING, PageRequest.of(0, BATCH_SIZE))
                .concatMap(this::publicarUno)
                .subscribe(
                        ok -> {
                        },
                        err -> log.error("❌ Error en el publicador de outbox", err));
    }

    private Mono<Void> publicarUno(OutboxEvent event) {
        // Intento de "lock" atómico: solo una instancia gana
        return outboxUpdate.markAsPublished(event.getId(), Instant.now())
                .flatMap(modified -> {
                    if (modified == 0) {
                        // Otra instancia ya lo procesó
                        return Mono.empty();
                    }
                    // Ganamos el lock → enviamos a Kafka
                    return enviar(event);
                })
                .onErrorResume(e -> manejarError(event, e));
    }

    private Mono<Void> enviar(OutboxEvent event) {
        return sender.send(Mono.just(
                SenderRecord.create(
                        new ProducerRecord<>(event.getTopic(),
                                event.getAggregateId(),
                                event.getPayload()),
                        event.getId())))
                .doOnNext(result -> log.info("✅ Outbox {} publicado (offset={})",
                        event.getId(),
                        result.recordMetadata().offset()))
                .doOnError(e -> log.error("❌ Error publicando outbox {}", event.getId(), e))
                .then();
    }

    private Mono<Void> manejarError(OutboxEvent event, Throwable e) {
        return outboxUpdate.registerFailure(event.getId(), e.getMessage(), MAX_RETRIES)
                .doOnSuccess(r -> log.error("❌ Fallo outbox {} (retry={})",
                        event.getId(), event.getRetryCount() + 1, e))
                .then();
    }
}