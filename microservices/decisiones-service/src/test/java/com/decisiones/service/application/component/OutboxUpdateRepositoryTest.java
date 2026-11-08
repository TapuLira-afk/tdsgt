package com.decisiones.service.application.component;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.domain.valueobject.OutboxStatus;
import com.decisiones.service.infrastructure.repository.OutboxRepository;

import reactor.test.StepVerifier;

@DataMongoTest
@Testcontainers
@Import(OutboxUpdateRepository.class)
class OutboxUpdateRepositoryTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.3");

    @Autowired
    OutboxUpdateRepository repository;
    @Autowired
    OutboxRepository outboxRepository;

    @BeforeEach
    void clean() {
        outboxRepository.deleteAll().block();
    }

    // =========================================================
    // markAsPublished
    // =========================================================

    @Test
    void markAsPublished_estadoPendiente_devuelveTrueYActualiza() {
        OutboxEvent event = persistir(OutboxStatus.PENDING, 0, "error previo");

        Instant processedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        StepVerifier.create(repository.markAsPublished(event.getId(), processedAt))
                .expectNext(true)
                .verifyComplete();

        OutboxEvent recargado = outboxRepository.findById(event.getId()).block();
        assertThat(recargado).isNotNull();
        assertThat(recargado.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(recargado.getProcessedAt()).isNotNull();
        assertThat(recargado.getLastError()).isNull(); // se limpia
    }

    @Test
    void markAsPublished_estadoYaPublicado_devuelveFalseYNoModifica() {
        OutboxEvent event = persistir(OutboxStatus.PUBLISHED, 0, null);
        Instant original = event.getProcessedAt();

        StepVerifier.create(repository.markAsPublished(event.getId(), Instant.now()))
                .expectNext(false)
                .verifyComplete();

        OutboxEvent recargado = outboxRepository.findById(event.getId()).block();
        assertThat(recargado.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(recargado.getProcessedAt()).isEqualTo(original);
    }

    @Test
    void markAsPublished_idInexistente_devuelveFalse() {
        StepVerifier.create(repository.markAsPublished("no-existe", Instant.now()))
                .expectNext(false)
                .verifyComplete();
    }

    // =========================================================
    // registerFailure
    // =========================================================

    @Test
    void registerFailure_bajoMaxRetries_incrementaYMantienePendiente() {
        OutboxEvent event = persistir(OutboxStatus.PENDING, 0, null);
        int maxRetries = 5;

        StepVerifier.create(repository.registerFailure(event.getId(), "boom", maxRetries))
                .expectNext(true)
                .verifyComplete();

        OutboxEvent recargado = outboxRepository.findById(event.getId()).block();
        assertThat(recargado.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(recargado.getRetryCount()).isEqualTo(1);
        assertThat(recargado.getLastError()).isEqualTo("boom");
        assertThat(recargado.getProcessedAt()).isNull(); // aún no está finalizado
    }

    @Test
    void registerFailure_alcanzaMaxRetries_marcaFallido() {
        // Antes de esta llamada retryCount=4 (== maxRetries-1); el incremento lo lleva
        // a 5
        OutboxEvent event = persistir(OutboxStatus.PENDING, 4, "previo");
        int maxRetries = 5;

        StepVerifier.create(repository.registerFailure(event.getId(), "definitivo", maxRetries))
                .expectNext(true)
                .verifyComplete();

        OutboxEvent recargado = outboxRepository.findById(event.getId()).block();
        assertThat(recargado.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(recargado.getRetryCount()).isEqualTo(5);
        assertThat(recargado.getLastError()).isEqualTo("definitivo");
        assertThat(recargado.getProcessedAt()).isNotNull();
    }

    @Test
    void registerFailure_errorDemasiadoLargo_seTruncaA500() {
        OutboxEvent event = persistir(OutboxStatus.PENDING, 0, null);
        String error = "x".repeat(1000);

        StepVerifier.create(repository.registerFailure(event.getId(), error, 5))
                .expectNext(true)
                .verifyComplete();

        OutboxEvent recargado = outboxRepository.findById(event.getId()).block();
        assertThat(recargado.getLastError()).hasSize(500);
    }

    @Test
    void registerFailure_errorNulo_seGuardaDesconocido() {
        OutboxEvent event = persistir(OutboxStatus.PENDING, 0, null);

        StepVerifier.create(repository.registerFailure(event.getId(), null, 5))
                .expectNext(true)
                .verifyComplete();

        OutboxEvent recargado = outboxRepository.findById(event.getId()).block();
        assertThat(recargado.getLastError()).isEqualTo("error desconocido");
    }

    @Test
    void registerFailure_eventoYaFallido_noSeModifica() {
        // Si el evento ya no está PENDING, las dos queries no modifican nada
        OutboxEvent event = persistir(OutboxStatus.FAILED, 5, "ya falló");

        StepVerifier.create(repository.registerFailure(event.getId(), "nuevo error", 5))
                .expectNext(true) // ⚠️ bug: devuelve true aunque no haga nada
                .verifyComplete();

        OutboxEvent recargado = outboxRepository.findById(event.getId()).block();
        assertThat(recargado.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(recargado.getRetryCount()).isEqualTo(5);
        assertThat(recargado.getLastError()).isEqualTo("ya falló");
    }

    @Test
    void registerFailure_idInexistente_devuelveTrueSinExcepcion() {
        // Documenta el mismo bug: si no existe, devuelve true igualmente
        StepVerifier.create(repository.registerFailure("no-existe", "boom", 5))
                .expectNext(true)
                .verifyComplete();
    }

    // =========================================================
    // helpers
    // =========================================================

    private OutboxEvent persistir(OutboxStatus status, int retryCount, String lastError) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        OutboxEvent event = OutboxEvent.builder()
                .id(java.util.UUID.randomUUID().toString())
                .aggregateId("1")
                .topic("decision.events")
                .eventType(com.trazabilidad.common.enums.EventType.TICKET_CLASIFICADO)
                .payload("{}")
                .status(status)
                .createdAt(now)
                .retryCount(retryCount)
                .lastError(lastError)
                .processedAt(status == OutboxStatus.PUBLISHED ? now : null)
                .build();
        return outboxRepository.save(event).block();
    }
}