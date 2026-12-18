package com.decisiones.service.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.trazabilidad.common.enums.EventType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Entidad de dominio que representa una decisión tomada por el motor Laya
 * sobre un ticket.
 *
 * <p>No depende de ningún framework de GraphQL: los tipos generados
 * (los {@code *TO}) se usan únicamente en la capa de infraestructura.</p>
 */
@Document("decisiones")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DecisionDocument {

    /** Identificador del evento que originó la decisión (también es el {@code _id}). */
    @Id
    private UUID eventId;

    /** Tipo de evento que generó la decisión. */
    private EventType eventType;

    /** Marca temporal ISO-8601 del evento original. */
    private String occurredAt;

    /** Ticket sobre el que se tomó la decisión. */
    @Indexed
    private Long ticketId;

    /** Código legible del ticket (TCK-2026-000001). */
    @Indexed
    private String codigo;

    /** Categoría asignada por el modelo. */
    private CategoriaTicket categoria;

    /** Urgencia asignada por el modelo. */
    private UrgenciaTicket urgencia;

    /** Confianza de la clasificación (0..1). */
    private Double probabilidad;

    /** Momento en el que se tomó la decisión. */
    private LocalDateTime fechaDecision;

    /** Texto analizado (título + descripción del ticket). */
    private String contexto;

    @Version
    private Long version;
}
