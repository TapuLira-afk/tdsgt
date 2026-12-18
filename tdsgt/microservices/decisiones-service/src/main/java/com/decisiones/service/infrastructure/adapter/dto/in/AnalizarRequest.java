package com.decisiones.service.infrastructure.adapter.dto.in;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Petición para analizar un texto con el motor de decisiones.
 */
public record AnalizarRequest(
        @NotNull(message = "ticketId es obligatorio") Long ticketId,
        @NotBlank(message = "texto es obligatorio") @Size(min = 3, max = 2000, message = "texto debe tener entre 3 y 2000 caracteres") String texto) {
}
