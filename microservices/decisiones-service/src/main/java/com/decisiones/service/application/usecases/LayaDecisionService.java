package com.decisiones.service.application.usecases;

import com.decisiones.service.domain.model.DecisionDocument;

import reactor.core.publisher.Mono;

public interface LayaDecisionService {
    Mono<DecisionDocument> decidir(Long ticketId, String texto);
}
