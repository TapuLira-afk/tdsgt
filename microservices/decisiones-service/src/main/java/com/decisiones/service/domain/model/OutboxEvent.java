package com.decisiones.service.domain.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import com.decisiones.service.graphql.codegen.OutboxStatusTO;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Document(collection = "outbox_events")
@Getter
@Setter
@Builder
public class OutboxEvent {
    @Id
    private String id;
    private String aggregateId;
    private String topic;
    private String payload;
    private OutboxStatusTO status;
    private Instant createdAt;
    private Instant processedAt;
    private int retryCount;

}