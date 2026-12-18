package com.decisiones.service.infrastructure.repository;

import java.util.Collection;
import java.util.UUID;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.data.domain.Pageable;

import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface DecisionRepository extends ReactiveMongoRepository<DecisionDocument, UUID> {

    Mono<DecisionDocument> findByTicketId(Long ticketId);

    Mono<Long> countByCategoria(CategoriaTicket categoria);

    Flux<DecisionDocument> findByCategoria(CategoriaTicket categoria);

    Flux<DecisionDocument> findByCategoriaAndUrgencia(CategoriaTicket categoria, UrgenciaTicket urgencia);

    Flux<DecisionDocument> findByTicketIdIn(Collection<Long> ticketIds);

    Flux<DecisionDocument> findByContextoContainingIgnoreCase(String texto);

    Flux<DecisionDocument> findTop10ByOrderByFechaDecisionDesc();

    Flux<DecisionDocument> findAllByOrderByFechaDecisionDesc(Pageable pageable);
}
