package com.decisiones.service.infrastructure.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.domain.valueobject.OutboxStatus;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface OutboxRepository extends ReactiveMongoRepository<OutboxEvent, String> {

    Flux<OutboxEvent> findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus status);

    Flux<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxStatus status);

    Mono<Long> countByStatus(OutboxStatus status);
}
