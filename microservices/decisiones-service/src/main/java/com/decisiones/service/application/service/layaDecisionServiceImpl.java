package com.decisiones.service.application.service;

import com.decisiones.service.application.usecases.layaDecisionService;
import com.decisiones.service.application.utils.LayaQuestionFactory;
import com.decisiones.service.domain.model.Decision;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.decisiones.service.infrastructure.adapter.dto.in.LayaResponseDto;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

@Service
public class layaDecisionServiceImpl implements layaDecisionService {

    private static final Logger log = LoggerFactory.getLogger(layaDecisionServiceImpl.class);

    private static final CategoriaTicket CATEGORIA_FALLBACK = CategoriaTicket.SOPORTE;
    private static final UrgenciaTicket URGENCIA_FALLBACK = UrgenciaTicket.NIVEL_3;

    private final LayaQuestionFactory questionFactory;
    private final RestClient restClient;
    private final RetryTemplate retryTemplate;

    public layaDecisionServiceImpl(
            LayaQuestionFactory questionFactory,
            @Value("${laya.base-url:http://localhost:8082}") String baseUrl) {

        this.questionFactory = questionFactory;

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMinutes(2));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();

        this.retryTemplate = RetryTemplate.builder()
                .maxAttempts(3)
                .exponentialBackoff(1_000, 2, 10_000)
                .retryOn(RestClientException.class)
                .build();
    }

    @Override
    public Decision decidir(Long ticketId, String texto) {
        // Defensa mínima: si llega vacío, fallback directo sin tocar la red
        if (texto == null || texto.isBlank()) {
            log.warn("Texto vacío para ticketId={}, usando fallback", ticketId);
            return construirFallback(ticketId, texto);
        }

        try {
            return retryTemplate.execute(ctx -> {
                if (ctx.getRetryCount() > 0) {
                    log.warn("Reintento {} para ticketId={}", ctx.getRetryCount(), ticketId);
                }
                return llamarLaya(ticketId, texto);
            });
        } catch (RestClientException e) {
            log.error("Laya falló tras reintentos para ticketId={}: {}",
                    ticketId, e.getMessage());
            return construirFallback(ticketId, texto);
        }
    }

    private Decision llamarLaya(Long ticketId, String texto) {
        Map<String, Object> payload = Map.of(
                "model", "laya",
                "input", texto,
                "questions", questionFactory.construir());

        LayaResponseDto response = restClient.post()
                .uri("/v1/decisions")
                .body(payload)
                .retrieve()
                .body(LayaResponseDto.class);

        if (response == null || response.answers() == null) {
            throw new RestClientException("Respuesta vacía de Laya");
        }
        return mapearRespuesta(ticketId, texto, response);
    }

    private Decision mapearRespuesta(Long ticketId, String texto, LayaResponseDto response) {
        LayaResponseDto.Answer catAnswer = response.porNombre("categoria");
        LayaResponseDto.Answer urgAnswer = response.porNombre("urgencia");

        if (catAnswer == null || urgAnswer == null) {
            log.warn("Laya no devolvió categoria/urgencia para ticketId={}", ticketId);
            return construirFallback(ticketId, texto);
        }

        CategoriaTicket categoria = CategoriaTicket.desdeTexto(catAnswer.choice());
        if (categoria == null) {
            log.warn("Categoría no reconocida '{}' para ticketId={}",
                    catAnswer.choice(), ticketId);
            categoria = CATEGORIA_FALLBACK;
        }

        UrgenciaTicket urgencia = (urgAnswer.score() == null)
                ? URGENCIA_FALLBACK
                : UrgenciaTicket.desdeScoreLaya(urgAnswer.score());

        return Decision.builder()
                .ticketId(ticketId)
                .categoria(categoria.getValor())
                .urgencia(urgencia.getValor())
                .probabilidad(catAnswer.confidence())
                .fechaDecision(LocalDateTime.now())
                .textoOriginal(texto)
                .build();
    }

    private Decision construirFallback(Long ticketId, String texto) {
        return Decision.builder()
                .ticketId(ticketId)
                .categoria(CATEGORIA_FALLBACK.getValor())
                .urgencia(URGENCIA_FALLBACK.getValor())
                .probabilidad(0.0)
                .fechaDecision(LocalDateTime.now())
                .textoOriginal(texto)
                .build();
    }
}