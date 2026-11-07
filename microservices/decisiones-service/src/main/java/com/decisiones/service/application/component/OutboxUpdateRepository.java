package com.decisiones.service.application.component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.domain.valueobject.OutboxStatus;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

/**
 * Actualizaciones atómicas sobre el outbox.
 */
@Component
@RequiredArgsConstructor
public class OutboxUpdateRepository {

    private final ReactiveMongoTemplate mongoTemplate;

    /**
     * Marca el evento como publicado. Devuelve {@code true} solo si el evento
     * seguía pendiente (evita publicar dos veces).
     */
    public Mono<Boolean> markAsPublished(String id, Instant processedAt) {
        Query query = Query.query(Criteria.where("_id").is(id)
                .and("status").is(OutboxStatus.PENDING));
        Update update = new Update()
                .set("status", OutboxStatus.PUBLISHED)
                .set("processedAt", processedAt)
                .set("lastError", null);

        return mongoTemplate.updateFirst(query, update, OutboxEvent.class)
                .map(result -> result.getModifiedCount() > 0);
    }

    /**
     * Incrementa el contador de reintentos y deja el evento pendiente de nuevo.
     * Si se supera el máximo de reintentos se marca como {@code FAILED}.
     */
    public Mono<Boolean> registerFailure(String id, String error, int maxRetries) {
        Query pending = Query.query(Criteria.where("_id").is(id)
                .and("status").is(OutboxStatus.PENDING));
        String mensaje = error == null ? "error desconocido" : error.substring(0, Math.min(error.length(), 500));

        Mono<Long> incremento = mongoTemplate.updateFirst(pending,
                new Update().inc("retryCount", 1).set("lastError", mensaje), OutboxEvent.class)
                .map(result -> result.getModifiedCount());

        Query agotado = Query.query(Criteria.where("_id").is(id)
                .and("status").is(OutboxStatus.PENDING)
                .and("retryCount").gte(maxRetries));
        Update marcarFallido = new Update().set("status", OutboxStatus.FAILED)
                .set("processedAt", Instant.now().truncatedTo(ChronoUnit.SECONDS));

        return incremento
                .then(mongoTemplate.updateFirst(agotado, marcarFallido, OutboxEvent.class))
                .map(result -> true);
    }
}
