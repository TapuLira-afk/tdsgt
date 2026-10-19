package com.decisiones.service.application.usecases;

import com.decisiones.service.domain.model.Decision;

public interface layaDecisionService {
    Decision decidir(Long ticketId, String texto);
}
