package com.decisiones.service.application.service.kafka;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.graphql.codegen.OutboxStatusTO;
import com.decisiones.service.infrastructure.repository.DecisionRepository;
import com.decisiones.service.infrastructure.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class DecisionServiceImpl {

    private final DecisionRepository decisionRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Transactional // reactivo: usa ReactiveMongoTransactionManager
    public Mono<DecisionDocument> crearDecision(DecisionDocument decision) {
        return decisionRepository.save(decision)
                .flatMap(saved -> {
                    OutboxEvent event = OutboxEvent.builder()
                            .aggregateId(saved.getEventId().toString())
                            .topic("decision.events")
                            .payload(serializar(saved))
                            .status(OutboxStatusTO.PENDING)
                            .createdAt(Instant.now())
                            .build();
                    return outboxRepository.save(event).thenReturn(saved);
                });
    }

    private String serializar(DecisionDocument doc) {
        try {
            return objectMapper.writeValueAsString(doc);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}