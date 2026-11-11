package com.decisiones.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.decisiones.service.application.exception.ValidacionException;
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

    @Id
    private String id;

    @Indexed(name = "idx_feedback_event")
    private UUID eventId;

    private Long ticketId;

    private CategoriaTicket categoriaPredicha;

    private Double probabilidadPredicha;

    private Integer urgenciaPredicha;

    private CategoriaTicket categoriaCorrecta;

    private Integer urgenciaCorrecta;

    @Indexed(name = "idx_feedback_correct")
    private Boolean esCorrecta;

    private MotivoCorreccionTO motivoCodigo;

    private String motivo;

    private String contexto;

    private String empleadoId;

    @Indexed(name = "idx_feedback_fecha")
    private LocalDateTime fechaFeedback;

    /**
     * Invariante de dominio. Se invoca en FeedbackServiceImpl antes de persistir.
     *
     * <ul>
     * <li>Confirmación (esCorrecta=true): sin categoría, sin motivo, sin
     * motivoCodigo.</li>
     * <li>Corrección (esCorrecta=false): requiere categoría y motivoCodigo;
     * motivo libre obligatorio solo si motivoCodigo = OTRO.</li>
     * </ul>
     */
    public void validarCoherencia() {
        if (esCorrecta == null) {
            throw new ValidacionException("esCorrecta es obligatorio");
        }

        if (Boolean.TRUE.equals(esCorrecta)) {
            if (categoriaCorrecta != null) {
                throw new ValidacionException(
                        "Confirmación no debe llevar categoriaCorrecta");
            }
            if (urgenciaCorrecta != null) {
                throw new ValidacionException(
                        "Confirmación no debe llevar urgenciaCorrecta");
            }
            if (motivoCodigo != null) {
                throw new ValidacionException(
                        "Confirmación no debe llevar motivoCodigo");
            }
            if (motivo != null && !motivo.isBlank()) {
                throw new ValidacionException(
                        "Confirmación no debe llevar motivo; use esCorrecta=false para corregir");
            }
            return;
        }

        // esCorrecta == false → corrección
        if (categoriaCorrecta == null) {
            throw new ValidacionException("Corrección requiere categoriaCorrecta");
        }
        if (motivoCodigo == null) {
            throw new ValidacionException("Corrección requiere motivoCodigo");
        }
        if (motivoCodigo == MotivoCorreccionTO.OTRO
                && (motivo == null || motivo.isBlank())) {
            throw new ValidacionException(
                    "motivo es obligatorio cuando motivoCodigo = OTRO");
        }
    }
}