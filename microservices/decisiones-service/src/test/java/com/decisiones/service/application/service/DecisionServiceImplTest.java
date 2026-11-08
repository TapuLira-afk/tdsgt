package com.decisiones.service.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import com.decisiones.service.application.usecases.LayaDecisionService;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.OutboxStatus;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.decisiones.service.infrastructure.repository.DecisionRepository;
import com.decisiones.service.infrastructure.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class DecisionServiceImplTest {

        @Mock
        LayaDecisionService laya;
        @Mock
        DecisionRepository decisionRepository;
        @Mock
        OutboxRepository outboxRepository;

        private final ObjectMapper objectMapper = new ObjectMapper();
        private DecisionServiceImpl service;

        @BeforeEach
        void setUp() {
                service = new DecisionServiceImpl(laya, decisionRepository, outboxRepository, objectMapper);
        }

        // =========================================================
        // procesarEvento
        // =========================================================

        @Test
        void procesarEvento_null_lanzaNpe() {
                assertThatThrownBy(() -> service.procesarEvento(null))
                                .isInstanceOf(NullPointerException.class)
                                .hasMessageContaining("event no puede ser null");
        }

        @Test
        void procesarEvento_sinEventId_emiteIllegalArgumentException() {
                KafkaResponseDto event = KafkaResponseDto.builder()
                                .ticketId(1L)
                                .tituloDescripcion("texto")
                                .build();

                StepVerifier.create(service.procesarEvento(event))
                                .expectErrorSatisfies(err -> {
                                        assertThat(err).isInstanceOf(IllegalArgumentException.class);
                                        assertThat(err.getMessage()).contains("eventId es obligatorio");
                                })
                                .verify();

                verifyNoInteractions(laya, decisionRepository);
        }

        @Test
        void procesarEvento_yaExiste_emiteVacioSinLlamarLaya() {
                UUID eventId = UUID.randomUUID();
                KafkaResponseDto event = evento(eventId, 42L, "texto");

                when(decisionRepository.existsById(eventId)).thenReturn(Mono.just(true));

                StepVerifier.create(service.procesarEvento(event))
                                .verifyComplete();

                verifyNoInteractions(laya);
                verify(decisionRepository, never()).save(any());
                verifyNoInteractions(outboxRepository);
        }

        @Test
        void procesarEvento_exitoso_enriqueceYGuardaOutbox() {
                UUID eventId = UUID.randomUUID();
                KafkaResponseDto event = evento(eventId, 42L, "no puedo entrar");
                DecisionDocument doc = decision(42L); // sin eventId ni fechaDecision
                doc.setFechaDecision(null);
                doc.setContexto(null);

                when(decisionRepository.existsById(eventId)).thenReturn(Mono.just(false));
                when(laya.decidir(eq(42L), anyString())).thenReturn(Mono.just(doc));
                when(decisionRepository.save(any(DecisionDocument.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));
                when(outboxRepository.save(any(OutboxEvent.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

                StepVerifier.create(service.procesarEvento(event))
                                .assertNext(saved -> {
                                        assertThat(saved.getTicketId()).isEqualTo(42L);
                                        assertThat(saved.getEventId()).isEqualTo(eventId);
                                        assertThat(saved.getEventType()).isEqualTo(EventType.TICKET_CLASIFICADO);
                                        assertThat(saved.getOccurredAt()).isEqualTo(event.occurredAt());
                                        assertThat(saved.getCodigo()).isEqualTo(event.codigo());
                                        assertThat(saved.getFechaDecision()).isNotNull();
                                        assertThat(saved.getContexto()).isEqualTo("no puedo entrar");
                                })
                                .verifyComplete();

                // Verifica outbox
                ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
                verify(outboxRepository).save(outboxCaptor.capture());
                OutboxEvent outbox = outboxCaptor.getValue();

                assertThat(outbox.getId()).isNotBlank();
                assertThat(outbox.getAggregateId()).isEqualTo("42");
                assertThat(outbox.getTopic()).isEqualTo("decision.events");
                assertThat(outbox.getEventType()).isEqualTo(EventType.TICKET_CLASIFICADO);
                assertThat(outbox.getStatus()).isEqualTo(OutboxStatus.PENDING);
                assertThat(outbox.getCreatedAt()).isNotNull();
                assertThat(outbox.getRetryCount()).isZero();
                assertThat(outbox.getPayload()).isNotBlank();
                // validación de que el payload es JSON válido
                assertThatCodeParse(outbox.getPayload());
        }

        @Test
        void procesarEvento_layaDevuelveVacio_emiteIllegalStateException() {
                UUID eventId = UUID.randomUUID();
                KafkaResponseDto event = evento(eventId, 7L, "texto");

                when(decisionRepository.existsById(eventId)).thenReturn(Mono.just(false));
                when(laya.decidir(eq(7L), anyString())).thenReturn(Mono.empty());

                StepVerifier.create(service.procesarEvento(event))
                                .expectErrorSatisfies(err -> {
                                        assertThat(err).isInstanceOf(IllegalStateException.class);
                                        assertThat(err.getMessage())
                                                        .contains("Laya no devolvió decisión para el ticket 7");
                                })
                                .verify();

                verify(decisionRepository, never()).save(any());
                verifyNoInteractions(outboxRepository);
        }

        @Test
        void procesarEvento_duplicateKeyEnSave_emiteVacio() {
                UUID eventId = UUID.randomUUID();
                KafkaResponseDto event = evento(eventId, 5L, "texto");
                DecisionDocument doc = decision(5L);

                when(decisionRepository.existsById(eventId)).thenReturn(Mono.just(false));
                when(laya.decidir(eq(5L), anyString())).thenReturn(Mono.just(doc));
                when(decisionRepository.save(any(DecisionDocument.class)))
                                .thenReturn(Mono.error(new DuplicateKeyException("dup")));

                StepVerifier.create(service.procesarEvento(event))
                                .verifyComplete();

                verifyNoInteractions(outboxRepository);
        }

        @Test
        void procesarEvento_contextoExcede2000_seTrunca() {
                UUID eventId = UUID.randomUUID();
                String tituloLargo = "x".repeat(2500);
                KafkaResponseDto event = evento(eventId, 9L, tituloLargo);
                DecisionDocument doc = decision(9L);
                doc.setContexto(null);

                when(decisionRepository.existsById(eventId)).thenReturn(Mono.just(false));
                when(laya.decidir(eq(9L), anyString())).thenReturn(Mono.just(doc));
                when(decisionRepository.save(any(DecisionDocument.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));
                when(outboxRepository.save(any(OutboxEvent.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

                StepVerifier.create(service.procesarEvento(event))
                                .assertNext(saved -> assertThat(saved.getContexto()).hasSize(2000))
                                .verifyComplete();
        }

        // =========================================================
        // registrarDecision
        // =========================================================

        @Test
        void registrarDecision_null_lanzaNpe() {
                assertThatThrownBy(() -> service.registrarDecision(null))
                                .isInstanceOf(NullPointerException.class)
                                .hasMessageContaining("document no puede ser null");
        }

        @Test
        void registrarDecision_exitoso_guardaDecisionYOutbox() {
                DecisionDocument doc = decision(99L);
                doc.setEventId(UUID.randomUUID());
                doc.setCodigo("TCK-99");
                doc.setContexto("contexto");

                when(decisionRepository.save(any(DecisionDocument.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));
                when(outboxRepository.save(any(OutboxEvent.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

                StepVerifier.create(service.registrarDecision(doc))
                                .assertNext(saved -> {
                                        assertThat(saved.getTicketId()).isEqualTo(99L);
                                        assertThat(saved.getEventId()).isEqualTo(doc.getEventId());
                                })
                                .verifyComplete();

                ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
                verify(outboxRepository).save(captor.capture());
                OutboxEvent outbox = captor.getValue();
                assertThat(outbox.getAggregateId()).isEqualTo("99");
                assertThat(outbox.getTopic()).isEqualTo("decision.events");
                assertThat(outbox.getStatus()).isEqualTo(OutboxStatus.PENDING);
                assertThat(outbox.getPayload()).isNotBlank();
                assertThatCodeParse(outbox.getPayload());
        }

        @Test
        void registrarDecision_duplicateKey_emiteVacio() {
                DecisionDocument doc = decision(1L);

                when(decisionRepository.save(any(DecisionDocument.class)))
                                .thenReturn(Mono.error(new DuplicateKeyException("dup")));

                StepVerifier.create(service.registrarDecision(doc))
                                .verifyComplete();

                verifyNoInteractions(outboxRepository);
        }

        @Test
        void registrarDecision_falloAlSerializar_emiteIllegalStateException() throws Exception {
                DecisionDocument doc = decision(1L);

                ObjectMapper failingMapper = mock(ObjectMapper.class);
                when(failingMapper.writeValueAsString(any()))
                                .thenThrow(new JsonProcessingException("boom") {
                                });

                DecisionServiceImpl failingService = new DecisionServiceImpl(
                                laya, decisionRepository, outboxRepository, failingMapper);

                when(decisionRepository.save(any(DecisionDocument.class)))
                                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

                StepVerifier.create(failingService.registrarDecision(doc))
                                .expectErrorSatisfies(err -> {
                                        assertThat(err).isInstanceOf(IllegalStateException.class);
                                        assertThat(err.getMessage()).contains("No se pudo serializar");
                                })
                                .verify();

                verifyNoInteractions(outboxRepository);
        }

        // =========================================================
        // existePorEvento
        // =========================================================

        @Test
        void existePorEvento_null_devuelveFalse() {
                StepVerifier.create(service.existePorEvento(null))
                                .expectNext(false)
                                .verifyComplete();

                verifyNoInteractions(decisionRepository);
        }

        @Test
        void existePorEvento_noNull_delegaEnRepositorio() {
                UUID id = UUID.randomUUID();
                when(decisionRepository.existsById(id)).thenReturn(Mono.just(true));

                StepVerifier.create(service.existePorEvento(id))
                                .expectNext(true)
                                .verifyComplete();

                verify(decisionRepository).existsById(id);
        }

        // =========================================================
        // helpers
        // =========================================================

        private KafkaResponseDto evento(UUID eventId, Long ticketId, String titulo) {
                return KafkaResponseDto.builder()
                                .eventId(eventId)
                                .ticketId(ticketId)
                                .tituloDescripcion(titulo)
                                .occurredAt(Instant.now().toString())
                                .codigo("TCK-" + ticketId)
                                .build();
        }

        private DecisionDocument decision(Long ticketId) {
                return DecisionDocument.builder()
                                .ticketId(ticketId)
                                .categoria(CategoriaTicket.SOPORTE)
                                .urgencia(UrgenciaTicket.NIVEL_3)
                                .probabilidad(0.5)
                                .fechaDecision(java.time.LocalDateTime.now())
                                .contexto("contexto")
                                .build();
        }

        private void assertThatCodeParse(String payload) {
                try {
                        assertThat(objectMapper.readTree(payload)).isNotNull();
                } catch (JsonProcessingException e) {
                        throw new AssertionError("Payload no es JSON válido: " + payload, e);
                }
        }
}