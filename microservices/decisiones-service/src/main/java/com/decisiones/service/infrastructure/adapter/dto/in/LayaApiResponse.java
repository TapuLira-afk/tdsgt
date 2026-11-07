package com.decisiones.service.infrastructure.adapter.dto.in;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Respuesta de {@code POST /v1/decide} del motor Laya.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LayaApiResponse(
        @JsonProperty("api_version") String apiVersion,
        @JsonProperty("request_id") String requestId,
        Map<String, LayaAnswerDto> answers) {

    /**
     * Devuelve la respuesta asociada a la pregunta {@code nombre}
     * (case-insensitive) o {@code null} si no existe.
     */
    public LayaAnswerDto porNombre(String nombre) {
        if (answers == null || nombre == null) {
            return null;
        }
        if (answers.containsKey(nombre)) {
            return answers.get(nombre);
        }
        return answers.entrySet().stream()
                .filter(e -> nombre.equalsIgnoreCase(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }
}
