package com.decisiones.service.infrastructure.adapter.dto.in;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LayaApiResponse(List<LayaAnswerDto> answers) {

    /**
     * Busca la respuesta de Laya cuyo {@code name} coincide con {@code nombre}
     * (case-insensitive). Devuelve {@code null} si no existe o si {@code answers}
     * es nulo.
     */
    public LayaAnswerDto porNombre(String nombre) {
        if (answers == null || nombre == null) {
            return null;
        }
        return answers.stream()
                .filter(a -> nombre.equalsIgnoreCase(a.name()))
                .findFirst()
                .orElse(null);
    }
}