package com.decisiones.service.application.usecases;

import com.decisiones.service.domain.model.OutboxEvent;

import reactor.core.publisher.Mono;

public interface DecisionProducer {
    Mono<Void> publicar(OutboxEvent event);
}
