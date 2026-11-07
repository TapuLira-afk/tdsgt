package com.decisiones.service.domain.valueobject;

/**
 * Estado de un evento del outbox.
 */
public enum OutboxStatus {
    PENDING,
    PUBLISHED,
    FAILED
}
