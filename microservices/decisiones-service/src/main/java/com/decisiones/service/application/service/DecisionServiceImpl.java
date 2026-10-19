package com.decisiones.service.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.decisiones.service.application.usecases.DecisionService;
import com.decisiones.service.application.usecases.layaDecisionService;
import com.decisiones.service.domain.model.Decision;
import com.decisiones.service.infrastructure.adapter.dto.in.DecisionResponseDto;
import com.decisiones.service.infrastructure.adapter.dto.on.DecisionRequestDto;
import com.decisiones.service.infrastructure.adapter.mapper.DecisionMapper;
import com.decisiones.service.infrastructure.repository.DecisionRepository;

import lombok.RequiredArgsConstructor;

@Service("decisionService")
@RequiredArgsConstructor
public class DecisionServiceImpl implements DecisionService {

    private final layaDecisionService layaEngine;
    private final DecisionRepository repository;
    private final DecisionMapper mapper;

    @Transactional
    @Override
    public DecisionResponseDto procesar(DecisionRequestDto dto) {
        // 1. Construir el texto para la IA
        String texto = dto.tituloDescripcion();

        // 2. Llamar al engine → devuelve una Decision (entidad)
        Decision decision = layaEngine.decidir(dto.ticketId(), texto);

        // 3. Guardar la ENTIDAD en MongoDB
        Decision saved = repository.save(decision);

        // 4. Mapear la entidad guardada (con id asignado por Mongo) al DTO de respuesta
        return mapper.toDto(saved);
    }
}
