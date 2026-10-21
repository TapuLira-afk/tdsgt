package com.decisiones.service.infrastructure.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.UUID;

import org.springdoc.core.converters.models.Pageable;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;

import com.decisiones.service.domain.model.DecisionDocument;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface DecisionRepository extends ReactiveMongoRepository<DecisionDocument, UUID> {

    // ===== Búsqueda por ticket (único) =====
    Mono<DecisionDocument> findByTicketId(Long ticketId);

    Mono<Boolean> existsByTicketId(Long ticketId);

    // ===== Búsqueda por categoría =====
    Flux<DecisionDocument> findByCategoria(String categoria);

    Flux<DecisionDocument> findByCategoria(String categoria, Pageable pageable);

    Mono<Long> countByCategoria(String categoria);

    // ===== Filtros combinados =====
    Flux<DecisionDocument> findByCategoriaAndUrgenciaGreaterThanEqual(String categoria, int urgencia);

    Flux<DecisionDocument> findByProbabilidadGreaterThan(double probabilidad);

    // ===== Rangos de fecha =====
    Flux<DecisionDocument> findByFechaDecisionBetween(LocalDateTime desde, LocalDateTime hasta);

    // ===== Búsqueda por lote =====
    Flux<DecisionDocument> findByTicketIdIn(Collection<Long> ticketIds);

    // ===== Búsqueda de texto (case-insensitive) =====
    Flux<DecisionDocument> findByTextoOriginalContainingIgnoreCase(String texto);

    // ===== Últimas N decisiones =====
    Flux<DecisionDocument> findTop10ByOrderByFechaDecisionDesc();

    Flux<DecisionDocument> findByOrderByFechaDecisionDesc(Pageable pageable);

    // ===== Borrado masivo =====
    Mono<Long> deleteByCategoria(String categoria);
}