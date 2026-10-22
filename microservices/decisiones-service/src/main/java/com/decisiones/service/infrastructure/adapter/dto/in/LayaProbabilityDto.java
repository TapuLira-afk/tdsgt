package com.decisiones.service.infrastructure.adapter.dto.in;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LayaProbabilityDto(String key, Float value) {
}