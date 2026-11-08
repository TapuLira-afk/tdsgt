package com.decisiones.service.infrastructure.adapter.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.decisiones.service.graphql.codegen.CategoriaTO;
import com.decisiones.service.graphql.codegen.DecisionTO;
import com.decisiones.service.graphql.codegen.EventTO;
import com.decisiones.service.graphql.codegen.UrgenciaTO;
import com.trazabilidad.common.dto.KafkaResponseDto;
import com.trazabilidad.common.enums.EventType;

class DecisionMapperTest {

    private final DecisionMapper mapper = new DecisionMapperImpl();

    // =========================================================
    // toGraphQl(DecisionDocument)
    // =========================================================

    @Test
    void toGraphQl_mapeaIdDesdeEventIdYElRestoPorNombre() {
        UUID eventId = UUID.randomUUID();
        DecisionDocument doc = DecisionDocument.builder()
                .eventId(eventId)
                .ticketId(42L)
                .categoria(CategoriaTicket.SOPORTE)
                .urgencia(UrgenciaTicket.NIVEL_3)
                .probabilidad(0.9)
                .fechaDecision(LocalDateTime.of(2026, 1, 1, 10, 0))
                .contexto("no puedo entrar")
                .build();

        DecisionTO dto = mapper.toGraphQl(doc);

        assertThat(dto).isNotNull();
        assertThat(dto.getId()).isEqualTo(eventId.toString());
        assertThat(dto.getTicketId()).isEqualTo(42L);
        assertThat(dto.getCategoria().name()).isEqualTo("SOPORTE");
        assertThat(dto.getProbabilidad()).isNotNull();
        assertThat(dto.getContexto()).isEqualTo("no puedo entrar");
    }

    @Test
    void toGraphQl_eventIdNulo_devuelveIdNulo() {
        DecisionDocument doc = DecisionDocument.builder()
                .ticketId(1L)
                .categoria(CategoriaTicket.SOPORTE)
                .build();

        DecisionTO dto = mapper.toGraphQl(doc);

        assertThat(dto).isNotNull();
        assertThat(dto.getId()).isNull();
    }

    @Test
    void toGraphQl_documentNulo_devuelveNull() {
        assertThat(mapper.toGraphQl((DecisionDocument) null)).isNull();
    }

    // =========================================================
    // toGraphQlList
    // =========================================================

    @Test
    void toGraphQlList_listaVacia_devuelveListaVacia() {
        assertThat(mapper.toGraphQlList(List.of())).isEmpty();
    }

    @Test
    void toGraphQlList_listaNula_devuelveNull() {
        assertThat(mapper.toGraphQlList(null)).isNull();
    }

    @Test
    void toGraphQlList_mapeaTodosLosElementos() {
        DecisionDocument d1 = DecisionDocument.builder().eventId(UUID.randomUUID()).ticketId(1L).build();
        DecisionDocument d2 = DecisionDocument.builder().eventId(UUID.randomUUID()).ticketId(2L).build();

        List<DecisionTO> dtos = mapper.toGraphQlList(List.of(d1, d2));

        assertThat(dtos).hasSize(2);
        assertThat(dtos).extracting(DecisionTO::getId)
                .containsExactly(d1.getEventId().toString(), d2.getEventId().toString());
    }

    // =========================================================
    // toDocument(KafkaResponseDto)
    // =========================================================

    @Test
    void toDocument_happyPath_mapeaCategoriaUrgenciaYEventType() {
        UUID eventId = UUID.randomUUID();
        KafkaResponseDto event = KafkaResponseDto.builder()
                .eventId(eventId)
                .ticketId(42L)
                .tituloDescripcion("no puedo entrar")
                .categoria("SOPORTE")
                .urgencia(3)
                .eventType("TICKET_CREADO")
                .build();

        DecisionDocument doc = mapper.toDocument(event);

        assertThat(doc).isNotNull();
        assertThat(doc.getTicketId()).isEqualTo(42L);
        assertThat(doc.getCategoria()).isEqualTo(CategoriaTicket.desdeTexto("SOPORTE"));
        assertThat(doc.getUrgencia()).isEqualTo(UrgenciaTicket.desdeValor(3));
        assertThat(doc.getEventType()).isEqualTo(EventType.TICKET_CREADO);
        assertThat(doc.getContexto()).isEqualTo("no puedo entrar");
        assertThat(doc.getFechaDecision()).isNull();
        assertThat(doc.getVersion()).isNull();
    }

    @Test
    void toDocument_eventTypeEnMinusculas_seNormaliza() {
        KafkaResponseDto event = KafkaResponseDto.builder()
                .eventType("ticket_creado")
                .build();

        DecisionDocument doc = mapper.toDocument(event);

        assertThat(doc.getEventType()).isEqualTo(EventType.TICKET_CREADO);
    }

    @Test
    void toDocument_eventTypeInvalido_devuelveNull() {
        KafkaResponseDto event = KafkaResponseDto.builder()
                .eventType("NO_EXISTE")
                .build();

        DecisionDocument doc = mapper.toDocument(event);

        assertThat(doc.getEventType()).isNull();
    }

    @Test
    void toDocument_categoriaDesconocida_devuelveNull() {
        KafkaResponseDto event = KafkaResponseDto.builder()
                .categoria("NO_EXISTE")
                .build();

        DecisionDocument doc = mapper.toDocument(event);

        assertThat(doc.getCategoria()).isNull();
    }

    @Test
    void toDocument_camposNulos_noRompen() {
        KafkaResponseDto event = KafkaResponseDto.builder().build();

        DecisionDocument doc = mapper.toDocument(event);

        assertThat(doc).isNotNull();
        assertThat(doc.getCategoria()).isNull();
        assertThat(doc.getUrgencia()).isNull();
        assertThat(doc.getEventType()).isNull();
        assertThat(doc.getContexto()).isNull();
    }

    @Test
    void toDocument_probabilidadNoNula_seMapeaADouble() {
        KafkaResponseDto event = KafkaResponseDto.builder()
                .probabilidad(new BigDecimal("0.85"))
                .build();

        DecisionDocument doc = mapper.toDocument(event);

        assertThat(doc).isNotNull();
        assertThat(doc.getProbabilidad()).isEqualTo(0.85);
    }

    @Test
    void toDocument_probabilidadNula_quedaNull() {
        KafkaResponseDto event = KafkaResponseDto.builder()
                .probabilidad(null)
                .build();

        DecisionDocument doc = mapper.toDocument(event);

        assertThat(doc.getProbabilidad()).isNull();
    }

    @Test
    void toDocument_dtoNulo_devuelveNull() {
        assertThat(mapper.toDocument(null)).isNull();
    }

    // =========================================================
    // Cobertura completa de los switches de enums (MapStruct)
    // =========================================================

    @ParameterizedTest
    @EnumSource(EventType.class)
    void toGraphQl_mapeaTodosLosEventType(EventType tipo) {
        DecisionDocument doc = DecisionDocument.builder()
                .eventId(UUID.randomUUID())
                .eventType(tipo)
                .build();

        DecisionTO dto = mapper.toGraphQl(doc);

        assertThat(dto.getEventType()).isEqualTo(EventTO.valueOf(tipo.name()));
    }

    @ParameterizedTest
    @EnumSource(CategoriaTicket.class)
    void toGraphQl_mapeaTodasLasCategorias(CategoriaTicket categoria) {
        DecisionDocument doc = DecisionDocument.builder()
                .eventId(UUID.randomUUID())
                .categoria(categoria)
                .build();

        DecisionTO dto = mapper.toGraphQl(doc);

        assertThat(dto.getCategoria()).isEqualTo(CategoriaTO.valueOf(categoria.name()));
    }

    @ParameterizedTest
    @EnumSource(UrgenciaTicket.class)
    void toGraphQl_mapeaTodasLasUrgencias(UrgenciaTicket urgencia) {
        DecisionDocument doc = DecisionDocument.builder()
                .eventId(UUID.randomUUID())
                .urgencia(urgencia)
                .build();

        DecisionTO dto = mapper.toGraphQl(doc);

        assertThat(dto.getUrgencia()).isEqualTo(UrgenciaTO.valueOf(urgencia.name()));
    }

    // =========================================================
    // Conversiones custom
    // =========================================================

    @Test
    void uuidToString_nullYNoNull() {
        assertThat(mapper.uuidToString(null)).isNull();
        UUID id = UUID.randomUUID();
        assertThat(mapper.uuidToString(id)).isEqualTo(id.toString());
    }

    @Test
    void stringToCategoria_nullBlankValidoEInvalido() {
        assertThat(mapper.stringToCategoria(null)).isNull();
        assertThat(mapper.stringToCategoria("   ")).isNull();
        assertThat(mapper.stringToCategoria("SOPORTE")).isEqualTo(CategoriaTicket.desdeTexto("SOPORTE"));
        assertThat(mapper.stringToCategoria("NO_EXISTE")).isNull();
    }

    @Test
    void integerToUrgencia_nullYValido() {
        assertThat(mapper.integerToUrgencia(null)).isNull();
        assertThat(mapper.integerToUrgencia(3)).isEqualTo(UrgenciaTicket.desdeValor(3));
    }

    @Test
    void stringToEventType_nullBlankValidoMinusculasEInvalido() {
        assertThat(mapper.stringToEventType(null)).isNull();
        assertThat(mapper.stringToEventType("   ")).isNull();
        assertThat(mapper.stringToEventType("TICKET_CREADO")).isEqualTo(EventType.TICKET_CREADO);
        assertThat(mapper.stringToEventType("  ticket_creado  ")).isEqualTo(EventType.TICKET_CREADO);
        assertThat(mapper.stringToEventType("NO_EXISTE")).isNull();
    }

    @Test
    void bigDecimalFromDouble_nullYNoNull() {
        assertThat(mapper.bigDecimalFromDouble(null)).isNull();
        assertThat(mapper.bigDecimalFromDouble(0.9)).isEqualByComparingTo(BigDecimal.valueOf(0.9));
    }
}