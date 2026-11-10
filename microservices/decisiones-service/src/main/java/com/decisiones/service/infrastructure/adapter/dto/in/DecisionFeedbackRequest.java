package com.decisiones.service.infrastructure.adapter.dto.in;

import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DecisionFeedbackRequest(
        @NotNull Boolean esCorrecta,
        CategoriaTicket categoriaCorrecta,
        UrgenciaTicket urgenciaCorrecta,
        String motivo,
        @NotBlank String empleadoId) {
    @AssertTrue(message = "Si es una corrección, categoriaCorrecta es obligatoria")
    public boolean isCorreccionCoherente() {
        return Boolean.TRUE.equals(esCorrecta) || categoriaCorrecta != null;
    }
}