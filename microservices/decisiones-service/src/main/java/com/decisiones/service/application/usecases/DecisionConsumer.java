package com.decisiones.service.application.usecases;

import org.springframework.kafka.support.Acknowledgment;

public interface DecisionConsumer {
    void onEvent(String eventJson, Acknowledgment acknowledgment);
}
