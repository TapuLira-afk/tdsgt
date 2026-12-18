package com.tickets.service.infraestructure.adapters.dto.on;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos de entrada para crear o actualizar un ticket.
 */
public record TicketRequestDto(

        @NotBlank(message = "el título es obligatorio")
        @Size(max = 200, message = "el título no puede superar 200 caracteres")
        String titulo,

        @NotBlank(message = "la descripción es obligatoria")
        @Size(max = 4000, message = "la descripción no puede superar 4000 caracteres")
        String descripcion,

        @Min(value = 1, message = "la urgencia debe estar entre 1 y 5")
        @Max(value = 5, message = "la urgencia debe estar entre 1 y 5")
        Integer urgencia) {
}
