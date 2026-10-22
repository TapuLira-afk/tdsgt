package com.decisiones.service.application.component;

import java.time.Duration;
import java.time.Instant;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.decisiones.service.graphql.codegen.OutboxStatusTO;
import com.decisiones.service.infrastructure.repository.OutboxRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxCleaner {

    private final OutboxRepository outboxRepository;

    @Scheduled(cron = "0 0 3 * * *") // todos los días a las 3 AM
    public void limpiar() {
        Instant cutoff = Instant.now().minus(Duration.ofDays(7));

        outboxRepository.deleteByStatusAndProcessedAtBefore(OutboxStatusTO.PUBLISHED, cutoff)
                .doOnSuccess(n -> log.info("🧹 Borrados {} eventos PUBLISHED antiguos", n))
                .subscribe();

        outboxRepository.deleteByStatusAndCreatedAtBefore(OutboxStatusTO.FAILED, cutoff)
                .doOnSuccess(n -> log.info("🧹 Borrados {} eventos FAILED antiguos", n))
                .subscribe();
    }
}