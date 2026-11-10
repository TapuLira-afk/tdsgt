package com.decisiones.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.graphql.codegen.MotivoCorreccionTO;

import java.time.LocalDateTime;
import java.util.UUID;

@Document(collection = "decision_feedback")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DecisionFeedback {

    /** ObjectId autogenerado por Mongo. */
    @Id
    private String id;

    /** Enlaza con {@code DecisionDocument.eventId}. */
    @Indexed(name = "idx_feedback_event")
    private UUID eventId;

    private Long ticketId;

    /** Snapshot de lo que predijo Laya (nombre del enum). */
    private CategoriaTicket categoriaPredicha;

    /** Confianza reportada por Laya, necesaria para calcular el ECE. */
    private Double probabilidadPredicha;

    private Integer urgenciaPredicha;

    /** Etiqueta real según el empleado. Null si solo confirma acierto. */
    private CategoriaTicket categoriaCorrecta;

    private Integer urgenciaCorrecta;

    /** {@code true} = confirmado acierto; {@code false} = corrección. */
    @Indexed(name = "idx_feedback_correct")
    private Boolean esCorrecta;

    private MotivoCorreccionTO motivoCodigo;

    /** Obligatorio cuando {@code esCorrecta = false}. */
    private String motivo;

    /** Texto del ticket en el momento de la decisión (para exportación a CSV). */
    private String contexto;

    /** Identificador del empleado que revisa. */
    private String empleadoId;

    @Indexed(name = "idx_feedback_fecha")
    private LocalDateTime fechaFeedback;

    /**
     * Invariante de dominio que en SQL era un CHECK constraint.
     * Se invoca en {@code FeedbackService} antes de persistir.
     */
    public void validarCoherencia() {
        if (Boolean.TRUE.equals(esCorrecta) && categoriaCorrecta != null) {
            throw new IllegalStateException(
                    "Confirmación no debe llevar categoriaCorrecta");
        }
        if (Boolean.FALSE.equals(esCorrecta) && categoriaCorrecta == null) {
            throw new IllegalStateException(
                    "Corrección requiere categoriaCorrecta");
        }
    }
}