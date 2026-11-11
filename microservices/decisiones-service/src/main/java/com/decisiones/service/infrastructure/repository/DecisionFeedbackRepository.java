package com.decisiones.service.infrastructure.repository;

import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

import com.decisiones.service.domain.model.DecisionFeedback;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.UUID;

public interface DecisionFeedbackRepository
                extends ReactiveCrudRepository<DecisionFeedback, String> {

        Flux<DecisionFeedback> findByEventId(UUID eventId);

        Mono<DecisionFeedback> findByEventIdAndEmpleadoId(UUID eventId, String empleadoId);

        Flux<DecisionFeedback> findByFechaFeedbackAfter(LocalDateTime desde);

        /**
         * Dataset listo para exportar a CSV de laya-train:
         * solo correcciones con contexto no nulo, proyectando únicamente
         * los tres campos que necesita el CSV.
         */
        @Aggregation(pipeline = {
                        "{ $match: { es_correcta: false, contexto: { $ne: null } } }",
                        "{ $project: { _id: 0, contexto: 1, categoria_correcta: 1, urgencia_correcta: 1 } }",
                        "{ $sort: { fecha_feedback: 1 } }"
        })
        Flux<DecisionFeedback> findForTraining();
}