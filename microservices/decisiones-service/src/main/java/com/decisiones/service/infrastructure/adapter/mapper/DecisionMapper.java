package com.decisiones.service.infrastructure.adapter.mapper;

import com.decisiones.service.domain.model.Decision;
import com.decisiones.service.infrastructure.adapter.dto.in.DecisionResponseDto;
import com.decisiones.service.infrastructure.adapter.dto.on.DecisionRequestDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface DecisionMapper {

    DecisionResponseDto toDto(Decision decision);

    List<DecisionResponseDto> toDtoList(List<Decision> decisions);

    // ------------------------------------------------------------------
    // DecisionRequestDto → Decision (semilla antes de que la IA decida)
    //
    // El DTO que llega de Kafka NO trae categoria/urgencia/probabilidad
    // (esos los calcula Laya). Tampoco trae id ni fechaDecision.
    // Por eso los ignoramos y dejamos que el engine los rellene.
    //
    // El 'texto' se pasa como segundo parámetro porque el engine
    // trabaja con "titulo + descripcion" concatenados.
    // ------------------------------------------------------------------
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categoria", ignore = true)
    @Mapping(target = "urgencia", ignore = true)
    @Mapping(target = "probabilidad", ignore = true)
    @Mapping(target = "fechaDecision", ignore = true)
    @Mapping(target = "textoOriginal", source = "texto")
    @Mapping(target = "ticketId", source = "dto.ticketId")
    Decision toSeedEntity(DecisionRequestDto dto, String texto);

    // ------------------------------------------------------------------
    // Helpers de conversión de tipos (MapStruct los invoca solo)
    // ------------------------------------------------------------------

    /** LocalDateTime → String ISO-8601 (para DTOs que lo prefieran como texto). */
    default String localDateTimeToString(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }

    /**
     * LocalDateTime → String (si el DTO lo recibe como String, se invoca
     * automáticamente).
     */
    default LocalDateTime stringToLocalDateTime(String value) {
        return value == null ? null : LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }
}