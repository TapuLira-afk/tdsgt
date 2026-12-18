package com.decisiones.service.application.component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.domain.valueobject.OutboxStatus;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Purga diaria de eventos antiguos del outbox.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxCleaner {

    private static final int RETENTION_DAYS = 7;
    private static final String STATUS = "status";
    private static final String PROCESSED_AT = "processedAt";
    private static final String CREATED_AT = "createdAt";

    private final ReactiveMongoTemplate mongoTemplate;

    @Scheduled(cron = "${outbox.cleaner.cron:0 0 3 * * *}")
    public void purgarAntiguos() {
        Instant corte = Instant.now().minus(RETENTION_DAYS, ChronoUnit.DAYS);

        Query publicados = Query.query(Criteria.where(STATUS).is(OutboxStatus.PUBLISHED)
                .and(PROCESSED_AT).lt(corte));
        Query fallidos = Query.query(Criteria.where(STATUS).is(OutboxStatus.FAILED)
                .and(CREATED_AT).lt(corte));

        mongoTemplate.remove(publicados, OutboxEvent.class)
                .doOnNext(result -> log.info("Outbox: {} eventos publicados purgados", result.getDeletedCount()))
                .subscribe(null, error -> log.error("Error purgando el outbox: {}", error.getMessage()));

        mongoTemplate.remove(fallidos, OutboxEvent.class)
                .doOnNext(result -> log.info("Outbox: {} eventos fallidos purgados", result.getDeletedCount()))
                .subscribe(null, error -> log.error("Error purgando el outbox: {}", error.getMessage()));
    }
}
