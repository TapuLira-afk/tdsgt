package com.decisiones.service.application.usecases;

import java.util.Optional;

import com.decisiones.service.infrastructure.adapter.dto.in.DecisionResponseDto;
import com.decisiones.service.infrastructure.adapter.dto.on.DecisionRequestDto;

public interface DecisionService {
    DecisionResponseDto guardarDecision(DecisionRequestDto decision);

    Optional<DecisionResponseDto> obtenerPorTicket(Long ticketId);
}
