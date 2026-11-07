package com.decisiones.service.application.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.decisiones.service.application.usecases.LayaDecisionService;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.OutboxStatus;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.decisiones.service.infrastructure.repository.DecisionRepository;
import com.decisiones.service.infrastructure.repository.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mongodb.DuplicateKeyException;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class DecisionServiceImplTest {

    @Mock
    private LayaDecisionService laya;
    @Mock
    private DecisionRepository decisionRepository;
    @Mock
    private OutboxRepository outboxRepository;

    private DecisionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DecisionServiceImpl(laya, decisionRepository, outboxRepository, new ObjectMapper());
    }

    private static KafkaResponseDto entrada(UUID eventId) {
        return new KafkaResponseDto(eventId, "TICKET_CREADO", "2026-01-01T00:00:00Z",
                7L, "TCK-2026-000007", "No puedo entrar - error 500", null, null, null,
                com.trazabilidad.common.enums.EstadoTicket.PENDIENTE, null, 0L);
    }

    @Test
    @DisplayName("procesarEvento enriquece la decisión y crea el outbox con la salida JSON")
    void procesarEvento() {
        UUID eventId = UUID.randomUUID();
        DecisionDocument propuesta = DecisionDocument.builder()
                .ticketId(7L)
                .categoria(CategoriaTicket.SOPORTE)
                .urgencia(UrgenciaTicket.NIVEL_2)
                .probabilidad(0.88)
                .build();

        when(decisionRepository.existsById(eventId)).thenReturn(Mono.just(false));
        when(laya.decidir(7L, "No puedo entrar - error 500")).thenReturn(Mono.just(propuesta));
        when(decisionRepository.save(any(DecisionDocument.class)))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(outboxRepository.save(any(OutboxEvent.class)))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.procesarEvento(entrada(eventId)))
                .expectNextMatches(doc -> eventId.equals(doc.getEventId())
                        && doc.getEventType() == EventType.TICKET_CLASIFICADO
                        && "TCK-2026-000007".equals(doc.getCodigo())
                        && doc.getFechaDecision() != null
                        && doc.getContexto().startsWith("No puedo entrar"))
                .verifyComplete();

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepository).save(captor.capture());
        OutboxEvent outbox = captor.getValue();

        org.assertj.core.api.Assertions.assertThat(outbox.getTopic()).isEqualTo("decision.events");
        org.assertj.core.api.Assertions.assertThat(outbox.getStatus()).isEqualTo(OutboxStatus.PENDING);
        org.assertj.core.api.Assertions.assertThat(outbox.getAggregateId()).isEqualTo("7");
        org.assertj.core.api.Assertions.assertThat(outbox.getPayload())
                .contains("TICKET_CLASIFICADO")
                .contains("\"urgencia\":2")
                .contains("SOPORTE");
    }

    @Test
    @DisplayName("Un evento ya procesado no vuelve a llamar a Laya")
    void eventoYaProcesado() {
        UUID eventId = UUID.randomUUID();
        when(decisionRepository.existsById(eventId)).thenReturn(Mono.just(true));

        StepVerifier.create(service.procesarEvento(entrada(eventId)))
                .verifyComplete();

        verifyNoInteractions(laya);
        verify(decisionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Una colisión de clave en Mongo se traga como evento duplicado")
    void colisionDeClave() {
        UUID eventId = UUID.randomUUID();
        when(decisionRepository.existsById(eventId)).thenReturn(Mono.just(false));
        when(laya.decidir(7L, "No puedo entrar - error 500"))
                .thenReturn(Mono.just(DecisionDocument.builder().ticketId(7L).build()));
        when(decisionRepository.save(any(DecisionDocument.class)))
                .thenReturn(Mono.error(org.mockito.Mockito.mock(DuplicateKeyException.class)));

        StepVerifier.create(service.procesarEvento(entrada(eventId)))
                .verifyComplete();
    }

    @Test
    @DisplayName("existePorEvento devuelve false si el id es null")
    void existePorEventoNull() {
        StepVerifier.create(service.existePorEvento(null))
                .expectNext(false)
                .verifyComplete();
    }

    @Test
    @DisplayName("procesarEvento rechaza eventos sin eventId")
    void eventoSinId() {
        KafkaResponseDto sinId = new KafkaResponseDto(null, "TICKET_CREADO", "x", 1L, "c", "t",
                null, null, null, com.trazabilidad.common.enums.EstadoTicket.PENDIENTE, null, 0L);

        StepVerifier.create(service.procesarEvento(sinId))
                .expectError(IllegalArgumentException.class)
                .verify();
    }

    @Test
    @DisplayName("La salida del outbox lleva la probabilidad con 0 decimales si es entera")
    void salidaProbabilidad() {
        UUID eventId = UUID.randomUUID();
        DecisionDocument propuesta = DecisionDocument.builder()
                .ticketId(1L)
                .categoria(CategoriaTicket.VENTAS)
                .urgencia(UrgenciaTicket.NIVEL_1)
                .probabilidad(1.0)
                .build();

        when(decisionRepository.existsById(eventId)).thenReturn(Mono.just(false));
        when(laya.decidir(1L, "texto")).thenReturn(Mono.just(propuesta));
        when(decisionRepository.save(any(DecisionDocument.class)))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(outboxRepository.save(any(OutboxEvent.class)))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.procesarEvento(new KafkaResponseDto(eventId, "TICKET_CREADO",
                "2026-01-01T00:00:00Z", 1L, "TCK-1", "texto", null, null, null,
                com.trazabilidad.common.enums.EstadoTicket.PENDIENTE, null, 0L)))
                .expectNextCount(1)
                .verifyComplete();

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepository).save(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getPayload())
                .contains(new BigDecimal("1.0").toString());
    }
}
