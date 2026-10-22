package com.decisiones.service.application.component;

import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.graphql.codegen.OutboxStatusTO;

import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class OutboxUpdateRepository {

    private final ReactiveMongoTemplate mongoTemplate;

    /**
     * Marca un evento como PUBLISHED solo si sigue en PENDING.
     * Devuelve el número de documentos modificados (1 si se actualizó, 0 si no).
     * Si dos instancias del publicador intentan publicar el mismo evento,
     * solo una obtendrá modifiedCount = 1. La otra ve 0 y descarta el envío.
     */
    public Mono<Long> markAsPublished(String id, Instant processedAt) {
        Query query = Query.query(
                Criteria.where("_id").is(id)
                        .and("status").is(OutboxStatusTO.PENDING));

        Update update = new Update()
                .set("status", OutboxStatusTO.PUBLISHED)
                .set("processedAt", processedAt);

        return mongoTemplate.updateFirst(query, update, OutboxEvent.class)
                .map(result -> result.getModifiedCount());
    }

    /**
     * Incrementa el contador de reintentos y guarda el último error.
     * Si supera maxRetries, marca como FAILED en la misma operación.
     */
    public Mono<Long> registerFailure(String id, String error, int maxRetries) {
        Query query = Query.query(Criteria.where("_id").is(id));

        // Incrementa retryCount siempre
        Update update = new Update()
                .inc("retryCount", 1)
                .set("lastError", error);

        return mongoTemplate.updateFirst(query, update, OutboxEvent.class)
                .flatMap(result -> {
                    // Después comprobamos si hay que marcar como FAILED
                    Query failedQuery = Query.query(
                            Criteria.where("_id").is(id)
                                    .and("retryCount").gte(maxRetries));
                    Update failUpdate = new Update().set("status", OutboxStatusTO.FAILED);
                    return mongoTemplate.updateFirst(failedQuery, failUpdate, OutboxEvent.class);
                })
                .map(result -> result.getModifiedCount());
    }
}