package com.decisiones.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.decisiones.service.application.usecases.FeedbackService;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.model.DecisionFeedback;
import com.decisiones.service.infrastructure.adapter.dto.in.DecisionFeedbackRequest;
import com.decisiones.service.infrastructure.repository.DecisionFeedbackRepository;
import com.decisiones.service.infrastructure.repository.DecisionRepository;

import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeedbackServiceImpl implements FeedbackService {

        private final DecisionRepository decisionRepository;
        private final DecisionFeedbackRepository feedbackRepository;

        public Mono<DecisionFeedback> registrar(UUID eventId, DecisionFeedbackRequest req) {
                return decisionRepository.findById(eventId)
                                .switchIfEmpty(Mono.error(new IllegalArgumentException(
                                                "No existe la decisión " + eventId)))
                                .flatMap(decision -> {
                                        DecisionFeedback fb = construir(decision, req);
                                        fb.validarCoherencia(); // invariante de dominio
                                        return feedbackRepository.save(fb);
                                })
                                .onErrorMap(DuplicateKeyException.class,
                                                e -> new IllegalStateException(
                                                                "El empleado ya emitió feedback para este evento", e))
                                .doOnNext(fb -> log.info(
                                                "Feedback registrado eventId={} esCorrecta={} empleado={}",
                                                eventId, fb.getEsCorrecta(), fb.getEmpleadoId()));
        }

        private DecisionFeedback construir(DecisionDocument d, DecisionFeedbackRequest r) {
                boolean correcta = Boolean.TRUE.equals(r.esCorrecta());
                return DecisionFeedback.builder()
                                .eventId(d.getEventId())
                                .ticketId(d.getTicketId())
                                .categoriaPredicha(d.getCategoria() != null ? d.getCategoria().name() : null)
                                .probabilidadPredicha(d.getProbabilidad())
                                .urgenciaPredicha(d.getUrgencia() != null ? d.getUrgencia().getValor() : null)
                                .categoriaCorrecta(correcta ? null
                                                : (r.categoriaCorrecta() != null ? r.categoriaCorrecta().name() : null))
                                .urgenciaCorrecta(correcta ? null
                                                : (r.urgenciaCorrecta() != null ? r.urgenciaCorrecta().getValor()
                                                                : null))
                                .esCorrecta(correcta)
                                .motivo(r.motivo())
                                .contexto(d.getContexto())
                                .empleadoId(r.empleadoId())
                                .fechaFeedback(LocalDateTime.now())
                                .build();
        }
}