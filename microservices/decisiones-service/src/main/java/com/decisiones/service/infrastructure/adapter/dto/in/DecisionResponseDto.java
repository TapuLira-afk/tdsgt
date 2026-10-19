package com.decisiones.service.infrastructure.adapter.dto.in;

import java.time.LocalDateTime;

public record DecisionResponseDto(
        String id,
        Long ticketId,
        String categoria,
        Integer urgencia,
        Double probabilidad,
        LocalDateTime fechaDecision,
        String textoOriginal) {
}
