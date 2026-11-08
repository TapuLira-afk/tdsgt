package com.decisiones.service.application.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.decisiones.service.application.usecases.DecisionProducer;
import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.domain.valueobject.OutboxStatus;
import com.decisiones.service.infrastructure.repository.OutboxRepository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock
    OutboxRepository outboxRepository;
    @Mock
    OutboxUpdateRepository outboxUpdateRepository;
    @Mock
    DecisionProducer decisionProducer;

    @InjectMocks
    OutboxPublisher publisher;

    @Test
    void publicarPendientes_sinPendientes_noPublicaNada() {
        when(outboxRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(Flux.empty());

        publisher.publicarPendientes();

        verifyNoInteractions(decisionProducer, outboxUpdateRepository);
    }

    @Test
    void publicarPendientes_publicaYMarcаTodosLosEventos() {
        OutboxEvent e1 = evento("1");
        OutboxEvent e2 = evento("2");

        when(outboxRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(Flux.just(e1, e2));
        when(decisionProducer.publicar(any())).thenReturn(Mono.empty());
        when(outboxUpdateRepository.markAsPublished(any(), any())).thenReturn(Mono.just(true));

        publisher.publicarPendientes();

        verify(decisionProducer).publicar(e1);
        verify(decisionProducer).publicar(e2);
        verify(outboxUpdateRepository).markAsPublished(eq("1"), any(Instant.class));
        verify(outboxUpdateRepository).markAsPublished(eq("2"), any(Instant.class));
        verify(outboxUpdateRepository, never()).registerFailure(any(), any(), anyInt());
    }

    @Test
    void publicarPendientes_procesaEnOrden_secuencial() {
        OutboxEvent e1 = evento("1");
        OutboxEvent e2 = evento("2");
        OutboxEvent e3 = evento("3");

        when(outboxRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(Flux.just(e1, e2, e3));
        when(decisionProducer.publicar(any())).thenReturn(Mono.empty());
        when(outboxUpdateRepository.markAsPublished(any(), any())).thenReturn(Mono.just(true));

        publisher.publicarPendientes();

        var inOrder = inOrder(decisionProducer);
        inOrder.verify(decisionProducer).publicar(e1);
        inOrder.verify(decisionProducer).publicar(e2);
        inOrder.verify(decisionProducer).publicar(e3);
    }

    @Test
    void publicarPendientes_siUnEventoFalla_continuaConElSiguiente() {
        OutboxEvent e1 = evento("1");
        OutboxEvent e2 = evento("2");

        when(outboxRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(Flux.just(e1, e2));
        // ✅ thenAnswer por id: robusto frente a problemas de equals() en OutboxEvent
        when(decisionProducer.publicar(any(OutboxEvent.class))).thenAnswer(inv -> {
            OutboxEvent ev = inv.getArgument(0);
            return "1".equals(ev.getId())
                    ? Mono.error(new RuntimeException("kafka caído"))
                    : Mono.empty();
        });
        when(outboxUpdateRepository.markAsPublished(any(), any())).thenReturn(Mono.just(true));
        when(outboxUpdateRepository.registerFailure(eq("1"), anyString(), eq(5)))
                .thenReturn(Mono.just(true));

        publisher.publicarPendientes();

        verify(outboxUpdateRepository).registerFailure(eq("1"), anyString(), eq(5));
        verify(outboxUpdateRepository).markAsPublished(eq("2"), any(Instant.class));
        // con Mono.defer, markAsPublished("1") NO debe haberse invocado
        verify(outboxUpdateRepository, never()).markAsPublished(eq("1"), any());
    }

    @Test
    void publicarPendientes_errorEnElStream_noPropagaExcepcion() {
        when(outboxRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(Flux.error(new RuntimeException("mongo caído")));

        publisher.publicarPendientes();

        verify(outboxRepository).findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        verifyNoInteractions(decisionProducer);
    }

    @Test
    void publicar_happyPath_invocaMarkAsPublishedConInstantReciente() {
        OutboxEvent e1 = evento("42");
        when(outboxRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(Flux.just(e1));
        when(decisionProducer.publicar(e1)).thenReturn(Mono.empty());
        when(outboxUpdateRepository.markAsPublished(eq("42"), any())).thenReturn(Mono.just(true));

        Instant antes = Instant.now();
        publisher.publicarPendientes();
        Instant despues = Instant.now();

        ArgumentCaptor<Instant> captor = ArgumentCaptor.forClass(Instant.class);
        verify(outboxUpdateRepository).markAsPublished(eq("42"), captor.capture());
        assertThat(captor.getValue()).isBetween(antes, despues);
    }

    @Test
    void publicar_markDevuelveFalse_noEsError() {
        OutboxEvent e1 = evento("1");
        when(outboxRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(Flux.just(e1));
        when(decisionProducer.publicar(e1)).thenReturn(Mono.empty());
        when(outboxUpdateRepository.markAsPublished(eq("1"), any())).thenReturn(Mono.just(false));

        publisher.publicarPendientes();

        verify(outboxUpdateRepository).markAsPublished(eq("1"), any());
        verify(outboxUpdateRepository, never()).registerFailure(any(), any(), anyInt());
    }

    @Test
    void publicar_fallaMarkAsPublished_despuesDePublicar_registraFallo() {
        OutboxEvent e1 = evento("1");
        when(outboxRepository.findTop100ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING))
                .thenReturn(Flux.just(e1));
        when(decisionProducer.publicar(e1)).thenReturn(Mono.empty());
        when(outboxUpdateRepository.markAsPublished(eq("1"), any()))
                .thenReturn(Mono.error(new RuntimeException("mongo caído")));
        when(outboxUpdateRepository.registerFailure(eq("1"), anyString(), eq(5)))
                .thenReturn(Mono.just(true));

        publisher.publicarPendientes();

        verify(outboxUpdateRepository).registerFailure(eq("1"), anyString(), eq(5));
    }

    private OutboxEvent evento(String id) {
        OutboxEvent e = new OutboxEvent();
        e.setId(id);
        e.setStatus(OutboxStatus.PENDING);
        e.setCreatedAt(Instant.now());
        return e;
    }
}