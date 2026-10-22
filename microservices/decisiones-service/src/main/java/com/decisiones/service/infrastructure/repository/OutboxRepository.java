package com.decisiones.service.infrastructure.repository;

import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.graphql.codegen.OutboxStatusTO;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Repository
public interface OutboxRepository extends ReactiveMongoRepository<OutboxEvent, String> {

    // ===== Lectura de pendientes (lo que usa el publicador) =====

    /**
     * Pendientes ordenados por fecha de creación (FIFO).
     * El publicador lo llama con PageRequest.of(0, batchSize).
     */
    Flux<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxStatusTO status, Pageable pageable);

    /**
     * Pendientes de un topic concreto (si tienes varios topics en la misma
     * colección).
     */
    Flux<OutboxEvent> findByStatusAndTopicOrderByCreatedAtAsc(
            OutboxStatusTO status, String topic, Pageable pageable);

    /**
     * Pendientes con menos de N reintentos (para no reintentar indefinidamente).
     */
    @Query("{ 'status': ?0, 'retryCount': { $lt: ?1 } }")
    Flux<OutboxEvent> findPendingWithMaxRetries(OutboxStatusTO status, int maxRetries, Pageable pageable);

    // ===== Conteos y comprobaciones =====

    Mono<Long> countByStatus(OutboxStatusTO status);

    Mono<Boolean> existsByAggregateIdAndStatus(String aggregateId, OutboxStatusTO status);

    // ===== Actualizaciones atómicas (para el publicador) =====

    /**
     * Marca como PUBLISHED de forma atómica, solo si sigue PENDING.
     * Evita que dos instancias del publicador procesen el mismo evento.
     */
    @Query(value = "{ '_id': ?0, 'status': 'PENDING' }", fields = "{}")
    Mono<Long> markAsPublished(String id, Instant processedAt);

    // Alternativa con Update (más limpia que @Query):
    // ver el OutboxUpdateRepository más abajo.

    // ===== Borrado (limpieza periódica) =====

    /**
     * Borra eventos PUBLISHED anteriores a una fecha.
     * Se llama desde un @Scheduled diario para no acumular outbox infinito.
     */
    Mono<Long> deleteByStatusAndProcessedAtBefore(OutboxStatusTO status, Instant before);

    /**
     * Borra eventos FAILED anteriores a una fecha (tras revisarlos).
     */
    Mono<Long> deleteByStatusAndCreatedAtBefore(OutboxStatusTO status, Instant before);
}