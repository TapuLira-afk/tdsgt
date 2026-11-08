package com.decisiones.service.application.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.domain.valueobject.OutboxStatus;
import com.mongodb.client.result.DeleteResult;

import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class OutboxCleanerTest {

    @Mock
    ReactiveMongoTemplate mongoTemplate;
    @InjectMocks
    OutboxCleaner cleaner;

    @Test
    void purgarAntiguos_ejecutaUnRemovePorCadaQuery() {
        stubRemoveOk();

        cleaner.purgarAntiguos();

        verify(mongoTemplate, times(2)).remove(any(Query.class), eq(OutboxEvent.class));
    }

    @Test
    void purgarAntiguos_filtraPublicadosPorProcessedAt() {
        stubRemoveOk();

        cleaner.purgarAntiguos();

        Query publicados = capturarQueryPorStatus(OutboxStatus.PUBLISHED);
        Document q = publicados.getQueryObject();
        // ✅ el valor es el enum, no el String
        assertThat(q.get("status")).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(q.get("processedAt", Document.class)).containsKey("$lt");
    }

    @Test
    void purgarAntiguos_filtraFallidosPorCreatedAt() {
        stubRemoveOk();

        cleaner.purgarAntiguos();

        Query fallidos = capturarQueryPorStatus(OutboxStatus.FAILED);
        Document q = fallidos.getQueryObject();
        assertThat(q.get("status")).isEqualTo(OutboxStatus.FAILED);
        assertThat(q.get("createdAt", Document.class)).containsKey("$lt");
    }

    @Test
    void purgarAntiguos_corteEsAhoraMenos7Dias() {
        stubRemoveOk();

        Instant antes = Instant.now().minus(7, ChronoUnit.DAYS).minusSeconds(2);
        cleaner.purgarAntiguos();
        Instant despues = Instant.now().minus(7, ChronoUnit.DAYS).plusSeconds(2);

        ArgumentCaptor<Query> captor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate, times(2)).remove(captor.capture(), eq(OutboxEvent.class));

        for (Query query : captor.getAllValues()) {
            // ✅ el valor es Instant, no Date
            Instant corte = query.getQueryObject().values().stream()
                    .filter(Document.class::isInstance)
                    .map(Document.class::cast)
                    .filter(d -> d.containsKey("$lt"))
                    .map(d -> d.get("$lt", Instant.class))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Query sin $lt: " + query));
            assertThat(corte).isBetween(antes, despues);
        }
    }

    @Test
    void purgarAntiguos_errorEnRemove_noPropagaExcepcion() {
        when(mongoTemplate.remove(any(Query.class), eq(OutboxEvent.class)))
                .thenReturn(Mono.error(new RuntimeException("mongo caído")));

        cleaner.purgarAntiguos();

        verify(mongoTemplate, times(2)).remove(any(Query.class), eq(OutboxEvent.class));
    }

    private void stubRemoveOk() {
        when(mongoTemplate.remove(any(Query.class), eq(OutboxEvent.class)))
                .thenReturn(Mono.just(DeleteResult.acknowledged(0)));
    }

    private Query capturarQueryPorStatus(OutboxStatus status) {
        ArgumentCaptor<Query> captor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate, times(2)).remove(captor.capture(), eq(OutboxEvent.class));
        return captor.getAllValues().stream()
                .filter(q -> status.equals(q.getQueryObject().get("status"))) // ✅ comparación con enum
                .findFirst()
                .orElseThrow(() -> new AssertionError("No se capturó query con status=" + status));
    }
}