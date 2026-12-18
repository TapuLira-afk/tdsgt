package com.decisiones.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.decisiones.service.application.exception.ConflictoException;
import com.decisiones.service.application.exception.ValidacionException;
import com.decisiones.service.application.usecases.FeedbackService;
import com.decisiones.service.application.usecases.LayaRetrainService;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.model.DecisionFeedback;
import com.decisiones.service.domain.model.OutboxEvent;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.OutboxStatus;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.decisiones.service.infrastructure.adapter.dto.in.DecisionFeedbackRequest;
import com.decisiones.service.infrastructure.repository.DecisionFeedbackRepository;
import com.decisiones.service.infrastructure.repository.DecisionRepository;
import com.decisiones.service.infrastructure.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EstadoTicket;
import com.trazabilidad.common.enums.EventType;

import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeedbackServiceImpl implements FeedbackService {

        private static final String TOPIC_DECISIONS = "decision.events";

        private final DecisionRepository decisionRepository;
        private final DecisionFeedbackRepository feedbackRepository;
        private final OutboxRepository outboxRepository;
        private final ObjectMapper objectMapper;
        private final LayaRetrainService layaRetrainService;

        @Override
        public Mono<DecisionFeedback> registrar(UUID eventId, DecisionFeedbackRequest req) {
                return decisionRepository.findById(eventId)
                                .switchIfEmpty(Mono.error(new IllegalArgumentException(
                                                "No existe la decisión " + eventId)))
                                .flatMap(decision -> {
                                        DecisionFeedback fb = construir(decision, req);
                                        fb.validarCoherencia();
                                        validarContraDecision(fb);

                                        // 1. Actualizamos el DecisionDocument
                                        DecisionDocument decisionActualizada = actualizarDecision(decision, fb);

                                        // 2. Guardamos todo de forma reactiva y encadenada
                                        return decisionRepository.save(decisionActualizada)
                                                        .flatMap(savedDecision -> feedbackRepository.save(fb))
                                                        .flatMap(savedFb -> outboxRepository.save(
                                                                        construirOutboxCorreccion(savedFb,
                                                                                        decisionActualizada))
                                                                        .thenReturn(savedFb));
                                })
                                .onErrorMap(DuplicateKeyException.class,
                                                e -> new ConflictoException(
                                                                "El empleado ya emitió feedback para este evento"))
                                .doOnNext(fb -> {
                                        log.info("Feedback y decisión actualizados eventId={} esCorrecta={} empleado={}",
                                                        eventId, fb.getEsCorrecta(), fb.getEmpleadoId());

                                        // 👇 DISPARADOR AUTOMÁTICO DE REENTRENAMIENTO
                                        // Solo se entrena si es una corrección real (esCorrecta = false)
                                        if (Boolean.FALSE.equals(fb.getEsCorrecta())) {
                                                log.info("Iniciando reentrenamiento automático por corrección en el ticket {}",
                                                                fb.getTicketId());
                                                layaRetrainService.exportarYEntrenar();
                                        }
                                });
        }

        // --- Método para actualizar el documento ---
        private DecisionDocument actualizarDecision(DecisionDocument d, DecisionFeedback fb) {
                if (Boolean.TRUE.equals(fb.getEsCorrecta())) {
                        return d;
                }

                d.setCategoria(fb.getCategoriaCorrecta());
                if (fb.getUrgenciaCorrecta() != null) {
                        d.setUrgencia(UrgenciaTicket.desdeValor(fb.getUrgenciaCorrecta()));
                }
                d.setEventType(EventType.TICKET_CORREGIDO);
                d.setFechaDecision(LocalDateTime.now());

                return d;
        }

        // ------------------------------------------------------------------
        // Construcción
        // ------------------------------------------------------------------

        private DecisionFeedback construir(DecisionDocument d, DecisionFeedbackRequest r) {
                boolean correcta = Boolean.TRUE.equals(r.esCorrecta());
                return DecisionFeedback.builder()
                                .eventId(d.getEventId())
                                .ticketId(d.getTicketId())
                                .categoriaPredicha(d.getCategoria())
                                .probabilidadPredicha(d.getProbabilidad())
                                .urgenciaPredicha(d.getUrgencia() != null ? d.getUrgencia().getValor() : null)
                                .categoriaCorrecta(correcta ? null : r.categoriaCorrecta())
                                .urgenciaCorrecta(correcta || r.urgenciaCorrecta() == null
                                                ? null
                                                : r.urgenciaCorrecta().getValor())
                                .esCorrecta(correcta)
                                .motivoCodigo(correcta ? null : r.motivoCodigo())
                                .motivo(correcta ? null : r.motivo())
                                .contexto(d.getContexto())
                                .empleadoId(r.empleadoId())
                                .fechaFeedback(LocalDateTime.now())
                                .build();
        }

        // ------------------------------------------------------------------
        // Validación cruzada con la decisión original
        // ------------------------------------------------------------------

        private void validarContraDecision(DecisionFeedback fb) {
                if (Boolean.TRUE.equals(fb.getEsCorrecta())) {
                        return;
                }
                boolean cambiaCategoria = fb.getCategoriaPredicha() != fb.getCategoriaCorrecta();
                boolean cambiaUrgencia = fb.getUrgenciaCorrecta() != null
                                && !fb.getUrgenciaCorrecta().equals(fb.getUrgenciaPredicha());

                if (!cambiaCategoria && !cambiaUrgencia) {
                        throw new ValidacionException(
                                        "La corrección no cambia ni categoría ni urgencia respecto a la predicción");
                }
        }

        // ------------------------------------------------------------------
        // Outbox → TICKET_CORREGIDO
        // ------------------------------------------------------------------

        private OutboxEvent construirOutboxCorreccion(DecisionFeedback fb, DecisionDocument d) {
                boolean confirmacion = Boolean.TRUE.equals(fb.getEsCorrecta());

                KafkaResponseDto payload = KafkaResponseDto.builder()
                                .eventId(UUID.randomUUID())
                                .eventType(EventType.TICKET_CORREGIDO.name())
                                .occurredAt(Instant.now().toString())
                                .ticketId(fb.getTicketId())
                                .codigo(d.getCodigo())
                                .tituloDescripcion(d.getContexto())
                                .categoria(confirmacion
                                                ? nombre(fb.getCategoriaPredicha())
                                                : nombre(fb.getCategoriaCorrecta()))
                                .urgencia(confirmacion
                                                ? fb.getUrgenciaPredicha()
                                                : fb.getUrgenciaCorrecta())
                                .probabilidad(BigDecimal.ZERO)
                                .estado(EstadoTicket.PROCESADO)
                                .decisionId(String.valueOf(d.getEventId()))
                                .version(null)
                                .build();

                try {
                        return OutboxEvent.builder()
                                        .id(UUID.randomUUID().toString())
                                        .aggregateId(String.valueOf(fb.getTicketId()))
                                        .topic(TOPIC_DECISIONS)
                                        .eventType(EventType.TICKET_CORREGIDO)
                                        .payload(objectMapper.writeValueAsString(payload))
                                        .status(OutboxStatus.PENDING)
                                        .createdAt(Instant.now())
                                        .retryCount(0)
                                        .build();
                } catch (JsonProcessingException e) {
                        throw new IllegalStateException("No se pudo serializar TICKET_CORREGIDO", e);
                }
        }

        private String nombre(CategoriaTicket c) {
                return c == null ? null : c.name();
        }
}