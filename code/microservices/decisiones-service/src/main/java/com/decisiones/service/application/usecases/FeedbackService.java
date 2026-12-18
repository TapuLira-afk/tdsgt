package com.decisiones.service.application.usecases;

import java.util.UUID;

import com.decisiones.service.domain.model.DecisionFeedback;
import com.decisiones.service.infrastructure.adapter.dto.in.DecisionFeedbackRequest;

import reactor.core.publisher.Mono;

public interface FeedbackService {
    Mono<DecisionFeedback> registrar(UUID eventId, DecisionFeedbackRequest req);
}
