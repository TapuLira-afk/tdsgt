package com.decisiones.service.infrastructure.adapter.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.decisiones.service.infrastructure.adapter.dto.in.LayaAnswerDto;
import com.decisiones.service.infrastructure.adapter.dto.in.LayaApiResponse;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

/**
 * Valida el contrato real de {@code POST /v1/decide} de Laya con una respuesta
 * de ejemplo: {@code answers} es un mapa nombre-pregunta → respuesta.
 */
class LayaApiResponseTest {

    private static final String RESPUESTA_LAYA = """
            {
              "api_version": "1",
              "request_id": "ticket-2",
              "engine": {"model": "multilingual", "backend": "torch"},
              "answers": {
                "categoria": {
                  "type": "choice",
                  "choice": "FACTURACION",
                  "probabilities": {"SOPORTE": 0.0, "VENTAS": 0.0, "FACTURACION": 1.0, "INFORMATICA": 0.0},
                  "confidence": 1.0
                },
                "urgencia": {
                  "type": "score",
                  "score": 0.0217,
                  "legend": {"0": "Muy baja", "1": "Baja", "2": "Media", "3": "Alta", "4": "Critica"},
                  "probabilities": {"0": 0.9874, "1": 0.0084, "2": 0.0012, "3": 0.0013, "4": 0.0018},
                  "confidence": 0.95
                }
              },
              "usage": {"latency_ms": 283.64}
            }
            """;

    @Test
    void parseaRespuestaRealDeLaya() throws Exception {
        LayaApiResponse response = new ObjectMapper().readValue(RESPUESTA_LAYA, LayaApiResponse.class);

        assertThat(response.apiVersion()).isEqualTo("1");
        assertThat(response.answers()).containsOnlyKeys("categoria", "urgencia");

        LayaAnswerDto categoria = response.porNombre("categoria");
        assertThat(categoria.choice()).isEqualTo("FACTURACION");
        assertThat(CategoriaTicket.desdeTexto(categoria.choice())).isEqualTo(CategoriaTicket.FACTURACION);

        LayaAnswerDto urgencia = response.porNombre("urgencia");
        assertThat(urgencia.score()).isEqualTo(0.0217);
        assertThat(UrgenciaTicket.desdeScoreLaya(urgencia.score())).isEqualTo(UrgenciaTicket.NIVEL_1);
    }

    @Test
    void porNombreEsCaseInsensitive() throws Exception {
        LayaApiResponse response = new ObjectMapper().readValue(RESPUESTA_LAYA, LayaApiResponse.class);

        assertThat(response.porNombre("CATEGORIA")).isNotNull();
        assertThat(response.porNombre("inexistente")).isNull();
    }
}
