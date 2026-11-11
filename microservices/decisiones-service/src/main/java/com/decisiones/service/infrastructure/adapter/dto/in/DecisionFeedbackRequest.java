package com.decisiones.service.infrastructure.adapter.dto.in;

import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.decisiones.service.graphql.codegen.MotivoCorreccionTO;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;

public record DecisionFeedbackRequest(

        @NotNull(message = "esCorrecta es obligatorio") Boolean esCorrecta,

        CategoriaTicket categoriaCorrecta,

        UrgenciaTicket urgenciaCorrecta,

        MotivoCorreccionTO motivoCodigo,

        @Size(max = 500, message = "El motivo no puede superar 500 caracteres") String motivo,

        @NotBlank(message = "empleadoId es obligatorio") String empleadoId) {

    @JsonIgnore
    @Schema(hidden = true)
    @AssertTrue(message = "Una corrección requiere categoriaCorrecta")
    public boolean isCategoriaCoherente() {
        return Boolean.TRUE.equals(esCorrecta) || categoriaCorrecta != null;
    }

    @JsonIgnore
    @Schema(hidden = true)
    @AssertTrue(message = "Una corrección requiere motivoCodigo")
    public boolean isMotivoCodigoCoherente() {
        return Boolean.TRUE.equals(esCorrecta) || motivoCodigo != null;
    }

    @JsonIgnore
    @Schema(hidden = true)
    @AssertTrue(message = "motivo es obligatorio cuando motivoCodigo = OTRO")
    public boolean isMotivoTextoCoherente() {
        if (Boolean.TRUE.equals(esCorrecta))
            return true;
        if (motivoCodigo != MotivoCorreccionTO.OTRO)
            return true;
        return motivo != null && !motivo.isBlank();
    }

    @JsonIgnore
    @Schema(hidden = true)
    @AssertTrue(message = "Una confirmación no debe llevar motivo ni motivoCodigo")
    public boolean isConfirmacionSinMotivo() {
        if (!Boolean.TRUE.equals(esCorrecta))
            return true;
        return motivo == null
                && motivoCodigo == null
                && categoriaCorrecta == null
                && urgenciaCorrecta == null;
    }
}