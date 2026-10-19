package com.decisiones.service.application.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.decisiones.service.application.usecases.DecisionService;
import com.decisiones.service.infrastructure.adapter.dto.in.DecisionResponseDto;
import com.decisiones.service.infrastructure.adapter.dto.on.DecisionRequestDto;

import lombok.RequiredArgsConstructor;

@Service("decisionService")
@RequiredArgsConstructor
public class DecisionServiceImpl implements DecisionService {

    @Override
    @Transactional
    public DecisionResponseDto guardarDecision(DecisionRequestDto decision) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'guardarDecision'");
    }

    @Override
    @Transactional
    public Optional<DecisionResponseDto> obtenerPorTicket(Long ticketId) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'obtenerPorTicket'");
    }

}
