package com.decisiones.service.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.decisiones.service.graphql.codegen.CategoriaTO;
import com.decisiones.service.graphql.codegen.EventTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Document(collection = "decisiones")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DecisionDocument {

    @Id
    private UUID eventId;

    private EventTO eventType;

    private String occurredAt;

    @Indexed(unique = true)
    private Long ticketId;

    @Indexed(unique = true)
    private String codigo;

    private CategoriaTO categoria;

    private Integer urgencia;

    private Double probabilidad;

    private LocalDateTime fechaDecision;

    private String contexto;

    @Version 
    private  Long version;

}