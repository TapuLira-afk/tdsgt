package com.decisiones.service.infrastructure.adapter.mapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.decisiones.service.graphql.codegen.DecisionTO;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface DecisionMapper {

    // ===== SALIDA: DecisionDocument -> DecisionTO (GraphQL/REST) =====
    @Mapping(target = "id", source = "eventId", qualifiedByName = "uuidToString")
    DecisionTO toGraphQl(DecisionDocument document);

    List<DecisionTO> toGraphQlList(List<DecisionDocument> documents);

    // ===== ENTRADA: KafkaResponseDto -> DecisionDocument =====
    @Mapping(target = "categoria", source = "categoria", qualifiedByName = "stringToCategoria")
    @Mapping(target = "eventType", source = "eventType", qualifiedByName = "stringToEventType")
    @Mapping(target = "urgencia", source = "urgencia", qualifiedByName = "integerToUrgencia")
    @Mapping(target = "contexto", source = "tituloDescripcion")
    @Mapping(target = "fechaDecision", ignore = true)
    @Mapping(target = "version", ignore = true)
    DecisionDocument toDocument(KafkaResponseDto event);

    // ===== Conversiones =====

    @Named("uuidToString")
    default String uuidToString(UUID uuid) {
        return uuid == null ? null : uuid.toString();
    }

    @Named("stringToCategoria")
    default CategoriaTicket stringToCategoria(String valor) {
        return valor == null || valor.isBlank() ? null : CategoriaTicket.desdeTexto(valor);
    }

    @Named("integerToUrgencia")
    default UrgenciaTicket integerToUrgencia(Integer valor) {
        return valor == null ? null : UrgenciaTicket.desdeValor(valor);
    }

    @Named("stringToEventType")
    default EventType stringToEventType(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return EventType.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    default BigDecimal bigDecimalFromDouble(Double valor) {
        return valor == null ? null : BigDecimal.valueOf(valor);
    }
}
