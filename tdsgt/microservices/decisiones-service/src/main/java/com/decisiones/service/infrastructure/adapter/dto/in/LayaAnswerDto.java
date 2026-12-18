package com.decisiones.service.infrastructure.adapter.dto.in;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Respuesta de Laya para una pregunta concreta.
 *
 * <p>Contrato real de {@code POST /v1/decide}: el objeto {@code answers} es un
 * mapa nombre-pregunta → respuesta. Para preguntas de tipo {@code choice}
 * interesan {@code choice} y {@code confidence}; para {@code score} interesan
 * {@code score} (media ponderada del índice [0..4]) y {@code probabilities}.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LayaAnswerDto(
        String type,
        String choice,
        Double score,
        Map<String, Double> probabilities,
        Double confidence) {
}
