package com.decisiones.service.infrastructure.adapter.dto.in;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LayaAnswerDto(
        String name,
        String type,
        String choice,
        Float score,
        List<LayaProbabilityDto> probabilities,
        Float confidence) {
}