package com.decisiones.service.infrastructure.adapter.dto.in;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LayaResponseDto(List<Answer> answers) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Answer(
            String name,
            String type,
            String choice,
            Double score,
            Map<String, Double> probabilities,
            double confidence) {
    }

    /** Devuelve la respuesta por nombre ("categoria", "urgencia", ...) o null. */
    public Answer porNombre(String name) {
        if (answers == null)
            return null;
        return answers.stream()
                .filter(a -> a.name() != null && a.name().equals(name))
                .findFirst()
                .orElse(null);
    }
}