package com.tickets.service.application.component;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tickets.service.application.usecases.TicketProducerService;
import com.tickets.service.infraestructure.repository.OutboxEventRepository;
import com.tickets.service.model.OutboxEvent;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherImplTest {

    @Mock
    private OutboxEventRepository outboxRepository;
    @Mock
    private TicketProducerService producer;

    private OutboxPublisherImpl publisher;

    @BeforeEach
    void setUp() {
        publisher = new OutboxPublisherImpl(outboxRepository, producer);
    }

    @Test
    void publicarPendientes_sinEventos_noInteractuaConProductor() {
        when(outboxRepository.lockPendientes(100)).thenReturn(List.of());

        publisher.publicarPendientes();

        verifyNoInteractions(producer);
    }

    @Test
    void publicarPendientes_pideBloqueDeComoMaximo100Eventos() {
        when(outboxRepository.lockPendientes(100)).thenReturn(List.of());

        publisher.publicarPendientes();

        verify(outboxRepository, times(1)).lockPendientes(100);
    }

    @Test
    void publicarPendientes_conUnEvento_publicaYMarcaPublicado() {
        Long aggregateId = 42L;
        OutboxEvent evento = evento(UUID.randomUUID(), aggregateId, "{\"foo\":\"bar\"}");
        when(outboxRepository.lockPendientes(100)).thenReturn(List.of(evento));

        publisher.publicarPendientes();

        verify(producer).sendTicketEventJson(aggregateId.toString(), "{\"foo\":\"bar\"}");
        verify(evento).marcarPublicado();
        verify(evento, never()).marcarError(anyString());
    }

    @Test
    void publicarPendientes_conVariosEventos_losPublicaEnOrden() {
        Long a1 = 1L;
        Long a2 = 2L;
        Long a3 = 3L;
        OutboxEvent e1 = evento(UUID.randomUUID(), a1, "p1");
        OutboxEvent e2 = evento(UUID.randomUUID(), a2, "p2");
        OutboxEvent e3 = evento(UUID.randomUUID(), a3, "p3");
        when(outboxRepository.lockPendientes(100)).thenReturn(List.of(e1, e2, e3));

        publisher.publicarPendientes();

        InOrder orden = inOrder(producer);
        orden.verify(producer).sendTicketEventJson(a1.toString(), "p1");
        orden.verify(producer).sendTicketEventJson(a2.toString(), "p2");
        orden.verify(producer).sendTicketEventJson(a3.toString(), "p3");

        verify(e1).marcarPublicado();
        verify(e2).marcarPublicado();
        verify(e3).marcarPublicado();
    }

    @Test
    void publicarPendientes_siProductorFalla_marcaErrorConMensajeDeLaExcepcion() {
        Long a = 99L;
        OutboxEvent evento = evento(UUID.randomUUID(), a, "payload");
        when(outboxRepository.lockPendientes(100)).thenReturn(List.of(evento));

        doThrow(new RuntimeException("kafka down"))
                .when(producer).sendTicketEventJson(a.toString(), "payload");

        publisher.publicarPendientes();

        verify(evento).marcarError("kafka down");
        verify(evento, never()).marcarPublicado();
    }

    @Test
    void publicarPendientes_siUnEventoFalla_continuaConLosDemas() {
        Long a1 = 10L;
        Long a2 = 20L;
        Long a3 = 30L;
        OutboxEvent e1 = evento(UUID.randomUUID(), a1, "p1");
        OutboxEvent e2 = evento(UUID.randomUUID(), a2, "p2");
        OutboxEvent e3 = evento(UUID.randomUUID(), a3, "p3");
        when(outboxRepository.lockPendientes(100)).thenReturn(List.of(e1, e2, e3));

        doThrow(new RuntimeException("boom"))
                .when(producer).sendTicketEventJson(a1.toString(), "p1");

        publisher.publicarPendientes();

        verify(e1).marcarError("boom");
        verify(e1, never()).marcarPublicado();
        verify(e2).marcarPublicado();
        verify(e3).marcarPublicado();
        verify(producer).sendTicketEventJson(a1.toString(), "p1");
        verify(producer).sendTicketEventJson(a2.toString(), "p2");
        verify(producer).sendTicketEventJson(a3.toString(), "p3");
    }

    @Test
    void publicarPendientes_siMarcarPublicadoLanza_marcaErrorYNoRompeElBucle() {
        OutboxEvent e1 = evento(UUID.randomUUID(), 1L, "p1");
        doThrow(new IllegalStateException("update failed")).when(e1).marcarPublicado();
        OutboxEvent e2 = evento(UUID.randomUUID(), 2L, "p2");
        when(outboxRepository.lockPendientes(100)).thenReturn(List.of(e1, e2));

        publisher.publicarPendientes();

        verify(e1).marcarError("update failed");
        verify(e2).marcarPublicado();
    }

    // helper
    private OutboxEvent evento(UUID id, Long aggregateId, String payload) {
        OutboxEvent e = mock(OutboxEvent.class);
        // getId() solo se usa en el log del catch -> puede no invocarse
        lenient().when(e.getId()).thenReturn(id);
        when(e.getAggregateId()).thenReturn(aggregateId);
        when(e.getPayload()).thenReturn(payload);
        return e;
    }
}