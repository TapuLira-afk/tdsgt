package com.decisiones.service.infrastructure.adapter.mapper;

import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;

import java.math.BigDecimal;
import java.util.UUID;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import com.decisiones.service.graphql.codegen.CategoriaTO;
import com.decisiones.service.graphql.codegen.DecisionTO;
import com.decisiones.service.graphql.codegen.EventTO;
import com.decisiones.service.graphql.codegen.UrgenciaTO;
import com.trazabilidad.common.dto.KafkaResponseDto;

import org.mapstruct.Named;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface DecisionMapper {

    // ===== SALIDA: DecisionDocument → DecisionTO (GraphQL) =====
    @Mapping(target = "id", source = "eventId", qualifiedByName = "uuidToString")
    @Mapping(target = "urgencia", source = "urgencia", qualifiedByName = "integerToUrgencia")
    DecisionTO toGraphQl(DecisionDocument doc);

    // ===== ENTRADA: KafkaResponseDto → DecisionDocument =====
    @Mapping(target = "categoria", source = "categoria", qualifiedByName = "stringToCategoria")
    @Mapping(target = "eventType", source = "eventType", qualifiedByName = "stringToEvent")
    @Mapping(target = "probabilidad", source = "probabilidad", qualifiedByName = "bigDecimalToDouble")
    @Mapping(target = "contexto", source = "tituloDescripcion")
    @Mapping(target = "fechaDecision", ignore = true)
    @Mapping(target = "version", ignore = true)
    DecisionDocument toDocumentEvent(KafkaResponseDto request);

    // ===== Conversiones (una por tipo, sin duplicados) =====

    @Named("uuidToString")
    default String uuidToString(UUID uuid) {
        return uuid == null ? null : uuid.toString();
    }

    @Named("stringToCategoria")
    default CategoriaTO stringToCategoria(String valor) {
        if (valor == null || valor.isBlank())
            return null;
        CategoriaTicket domain = CategoriaTicket.desdeTexto(valor);
        return domain == null ? null : CategoriaTO.valueOf(domain.name());
    }

    @Named("integerToUrgencia")
    default UrgenciaTO integerToUrgencia(Integer valor) {
        if (valor == null)
            return null;
        UrgenciaTicket domain = UrgenciaTicket.desdeValor(valor);
        return domain == null ? null : UrgenciaTO.valueOf(domain.name());
    }

    @Named("stringToEvent")
    default EventTO stringToEvent(String valor) {
        if (valor == null || valor.isBlank())
            return null;
        try {
            return EventTO.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Named("bigDecimalToDouble")
    default Double bigDecimalToDouble(BigDecimal valor) {
        return valor == null ? null : valor.doubleValue();
    }
}
