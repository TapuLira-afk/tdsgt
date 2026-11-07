package com.decisiones.service.infrastructure.adapter.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.decisiones.service.graphql.codegen.DecisionTO;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

class DecisionMapperTest {

    private final DecisionMapper mapper = Mappers.getMapper(DecisionMapper.class);

    @Test
    @DisplayName("toDocument convierte el evento Kafka a documento de dominio")
    void toDocument() {
        KafkaResponseDto event = new KafkaResponseDto(UUID.randomUUID(), "TICKET_CREADO",
                "2026-01-01T00:00:00Z", 9L, "TCK-9", "t - d", "facturacion", 4,
                new BigDecimal("0.5"), com.trazabilidad.common.enums.EstadoTicket.PENDIENTE, null, 0L);

        DecisionDocument doc = mapper.toDocument(event);

        assertThat(doc.getEventId()).isEqualTo(event.eventId());
        assertThat(doc.getEventType()).isEqualTo(EventType.TICKET_CREADO);
        assertThat(doc.getTicketId()).isEqualTo(9L);
        assertThat(doc.getCodigo()).isEqualTo("TCK-9");
        assertThat(doc.getCategoria()).isEqualTo(CategoriaTicket.FACTURACION);
        assertThat(doc.getUrgencia()).isEqualTo(UrgenciaTicket.NIVEL_4);
        assertThat(doc.getProbabilidad()).isEqualTo(0.5);
        assertThat(doc.getContexto()).isEqualTo("t - d");
        assertThat(doc.getOccurredAt()).isEqualTo("2026-01-01T00:00:00Z");
        assertThat(doc.getFechaDecision()).isNull();
    }

    @Test
    @DisplayName("toDocument acepta valores desconocidos sin romper")
    void toDocumentValoresDesconocidos() {
        KafkaResponseDto event = new KafkaResponseDto(UUID.randomUUID(), "NO_EXISTE",
                "x", 1L, "c", "t", "OTRA", 9, null, null, null, null);

        DecisionDocument doc = mapper.toDocument(event);

        assertThat(doc.getCategoria()).isNull();
        assertThat(doc.getUrgencia()).isNull();
        assertThat(doc.getEventType()).isNull();
    }

    @Test
    @DisplayName("toGraphQl mapea el id y los enums generados")
    void toGraphQl() {
        UUID id = UUID.randomUUID();
        DecisionDocument doc = DecisionDocument.builder()
                .eventId(id)
                .eventType(EventType.TICKET_CLASIFICADO)
                .codigo("TCK-1")
                .ticketId(1L)
                .categoria(CategoriaTicket.VENTAS)
                .urgencia(UrgenciaTicket.NIVEL_5)
                .probabilidad(0.42)
                .fechaDecision(LocalDateTime.of(2026, 1, 1, 10, 0))
                .contexto("ctx")
                .version(2L)
                .build();

        DecisionTO to = mapper.toGraphQl(doc);

        assertThat(to.getId()).isEqualTo(id.toString());
        assertThat(to.getCodigo()).isEqualTo("TCK-1");
        assertThat(to.getTicketId()).isEqualTo(1L);
        assertThat(to.getCategoria().name()).isEqualTo("VENTAS");
        assertThat(to.getUrgencia().name()).isEqualTo("NIVEL_5");
        assertThat(to.getProbabilidad()).isEqualTo(0.42);
        assertThat(to.getEventType().name()).isEqualTo("TICKET_CLASIFICADO");
    }

    @Test
    @DisplayName("toGraphQl soporta documentos incompletos")
    void toGraphQlVacio() {
        DecisionTO to = mapper.toGraphQl(DecisionDocument.builder().build());

        assertThat(to.getId()).isNull();
        assertThat(to.getCategoria()).isNull();
        assertThat(to.getUrgencia()).isNull();
    }
}
