package com.decisiones.service.application.usecases;

import com.decisiones.service.infrastructure.adapter.dto.in.DecisionResponseDto;
import com.decisiones.service.infrastructure.adapter.dto.on.DecisionRequestDto;

public interface DecisionService {
    DecisionResponseDto procesar(DecisionRequestDto dto);
}
