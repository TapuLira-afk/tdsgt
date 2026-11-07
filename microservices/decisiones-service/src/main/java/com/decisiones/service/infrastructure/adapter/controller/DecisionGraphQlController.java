package com.decisiones.service.infrastructure.adapter.controller;

import java.util.UUID;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.decisiones.service.application.usecases.DecisionService;
import com.decisiones.service.application.usecases.LayaDecisionService;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.graphql.codegen.DecisionTO;
import com.decisiones.service.infrastructure.adapter.mapper.DecisionMapper;
import com.decisiones.service.infrastructure.repository.DecisionRepository;
import com.mongodb.DuplicateKeyException;
import com.trazabilidad.common.enums.EventType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Adaptador de entrada GraphQL.
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class DecisionGraphQlController {

    private static final int LIMITE_POR_DEFECTO = 20;

    private final DecisionRepository decisionRepository;
    private final DecisionMapper decisionMapper;
    private final LayaDecisionService laya;
    private final DecisionService decisionService;

    @QueryMapping
    public Mono<DecisionTO> decision(@Argument String eventId) {
        return Mono.fromCallable(() -> UUID.fromString(eventId))
                .onErrorMap(e -> new IllegalArgumentException("eventId no es un UUID válido: " + eventId))
                .flatMap(decisionRepository::findById)
                .map(decisionMapper::toGraphQl);
    }

    @QueryMapping
    public Flux<DecisionTO> decisiones(@Argument Integer limit) {
        int maximo = limit == null || limit <= 0 ? LIMITE_POR_DEFECTO : Math.min(limit, 200);
        return decisionRepository.findAll().take(maximo).map(decisionMapper::toGraphQl);
    }

    @MutationMapping
    public Mono<DecisionTO> analizar(@Argument Long ticketId, @Argument String texto) {
        if (ticketId == null) {
            return Mono.error(new IllegalArgumentException("ticketId es obligatorio"));
        }
        return laya.decidir(ticketId, texto)
                .map(documento -> prepararManual(documento, ticketId))
                .flatMap(decisionService::registrarDecision)
                .map(decisionMapper::toGraphQl)
                .doOnNext(dto -> log.info("Análisis manual registrado para el ticket {}: {}", ticketId,
                        dto.getCategoria()))
                .onErrorResume(DuplicateKeyException.class, e -> {
                    log.warn("El ticket {} ya tiene una decisión, se ignora el nuevo análisis", ticketId);
                    return Mono.error(new IllegalStateException("El ticket ya tiene una decisión registrada"));
                });
    }

    private DecisionDocument prepararManual(DecisionDocument documento, Long ticketId) {
        documento.setEventId(UUID.randomUUID());
        documento.setEventType(EventType.TICKET_CLASIFICADO);
        documento.setOccurredAt(java.time.Instant.now().toString());
        documento.setCodigo("MANUAL-" + ticketId);
        return documento;
    }
}
