package com.decisiones.service.domain.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import com.decisiones.service.domain.valueobject.OutboxStatus;
import com.trazabilidad.common.enums.EventType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Evento pendiente de publicar en Kafka (patrón transactional outbox).
 */
@Document("outbox_events")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboxEvent {

    // Constantes de nombre de propiedad para consultas type-safe
    public static final String PROP_ID = "id";
    public static final String PROP_STATUS = "status";
    public static final String PROP_PROCESSED_AT = "processedAt";
    public static final String PROP_RETRY_COUNT = "retryCount";
    public static final String PROP_LAST_ERROR = "lastError";

    @Id
    private String id;

    private String aggregateId;

    private String topic;

    private EventType eventType;

    /** Payload JSON ya serializado que se enviará a Kafka. */
    private String payload;

    private OutboxStatus status;

    private Instant createdAt;

    private Instant processedAt;

    private int retryCount;

    private String lastError;
}
