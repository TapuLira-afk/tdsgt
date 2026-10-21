package com.decisiones.service.infrastructure.adapter.mapper;

import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import com.decisiones.service.graphql.codegen.CategoriaTO;
import com.decisiones.service.graphql.codegen.DecisionInputTO;
import com.decisiones.service.graphql.codegen.DecisionTO;
import com.decisiones.service.graphql.codegen.EstadoTO;
import com.decisiones.service.graphql.codegen.EventTO;
import com.decisiones.service.graphql.codegen.UrgenciaTO;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EstadoTicket;
import com.trazabilidad.common.enums.EventType;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface DecisionMapper {

    @Mapping(target = "categoria", expression = "java(toCategoriaTO(doc.getCategoria()))")
    @Mapping(target = "urgencia", expression = "java(toUrgenciaTO(doc.getUrgencia()))")
    DecisionTO toGraphQl(DecisionDocument doc);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categoria", expression = "java(toCategoriaValor(input.getCategoria()))")
    @Mapping(target = "urgencia", expression = "java(toUrgenciaValor(input.getUrgencia()))")
    DecisionDocument toDocument(DecisionInputTO input);

    @Mapping(target = "contexto", source = "tituloDescripcion")
    DecisionDocument toDocumentEvent(KafkaResponseDto request);

    // CategoriaTO → CategoriaTicket → String
    default String toCategoriaValor(CategoriaTO to) {
        return to == null ? null : CategoriaTicket.valueOf(to.name()).getValor();
    }

    // UrgenciaTO → UrgenciaTicket → int
    default Integer toUrgenciaValor(UrgenciaTO to) {
        return to == null ? null : UrgenciaTicket.valueOf(to.name()).getValor();
    }

    // String persistido → CategoriaTicket → CategoriaTO
    default CategoriaTO toCategoriaTO(String valor) {
        CategoriaTicket domain = CategoriaTicket.desdeTexto(valor);
        return domain == null ? null : CategoriaTO.valueOf(domain.name());
    }

    // Integer persistido → UrgenciaTicket → UrgenciaTO
    default UrgenciaTO toUrgenciaTO(Integer valor) {
        UrgenciaTicket domain = UrgenciaTicket.desdeValor(valor);
        return domain == null ? null : UrgenciaTO.valueOf(domain.name());
    }

    default EventTO toEventTO(String valor) {
        EventType domain = EventType.valueOf(valor);
        return domain == null ? null : EventTO.valueOf(domain.name());
    }

    default String toEventValor(EventTO to) {
        return to == null ? null : EventType.valueOf(to.name()).name();
    }

    default EstadoTO toEstadoTO(String valor) {
        EstadoTicket domain = EstadoTicket.valueOf(valor);
        return domain == null ? null : EstadoTO.valueOf(domain.name());
    }

    default String toEstadoValor(EstadoTO to) {
        return to == null ? null : EstadoTicket.valueOf(to.name()).name();
    }


}