package com.decisiones.service.application.service;

import com.decisiones.service.application.usecases.LayaDecisionService;
import com.decisiones.service.application.utils.LayaQuestionFactory;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.decisiones.service.graphql.codegen.CategoriaTO;
import com.decisiones.service.infrastructure.adapter.dto.in.LayaAnswerDto;
import com.decisiones.service.infrastructure.adapter.dto.in.LayaApiResponse;

import io.netty.channel.ChannelOption;

import reactor.util.retry.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.StructuredTaskScope.TimeoutException;

@Service
public class LayaDecisionServiceImpl implements LayaDecisionService {

    private static final Logger log = LoggerFactory.getLogger(LayaDecisionServiceImpl.class);

    private static final CategoriaTicket CATEGORIA_FALLBACK = CategoriaTicket.SOPORTE;
    private static final UrgenciaTicket URGENCIA_FALLBACK = UrgenciaTicket.NIVEL_3;

    private final LayaQuestionFactory questionFactory;
    private final WebClient webClient;
    private final Retry retrySpec;

    public LayaDecisionServiceImpl(
            LayaQuestionFactory questionFactory,
            WebClient.Builder webClientBuilder,
            @Value("${laya.base-url:http://laya:8765}") String baseUrl) {

        this.questionFactory = questionFactory;

        // Log de verificación: en el arranque verás a qué URL apunta realmente
        log.info("LayaDecisionService inicializado con base-url = {}", baseUrl);

        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofMinutes(2))
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5_000);

        this.webClient = webClientBuilder
                .baseUrl(baseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();

        this.retrySpec = Retry.backoff(3, Duration.ofSeconds(1))
                .maxBackoff(Duration.ofSeconds(10))
                .filter(this::esErrorReintentable);
    }

    @Override
    public Mono<DecisionDocument> decidir(Long ticketId, String texto) {
        if (texto == null || texto.isBlank()) {
            log.warn("Texto vacío para ticketId={}, usando fallback", ticketId);
            return Mono.just(construirFallback(ticketId, texto));
        }

        return llamarLaya(ticketId, texto)
                .retryWhen(retrySpec)
                .onErrorResume(e -> {
                    log.error("Laya falló para ticketId={}: {}", ticketId, e.getMessage());
                    return Mono.just(construirFallback(ticketId, texto));
                });
    }

    private Mono<DecisionDocument> llamarLaya(Long ticketId, String texto) {
        Map<String, Object> payload = Map.of(
                "model", "laya",
                "input", texto,
                "questions", questionFactory.construir());

        return webClient.post()
                .uri("/v1/decisions")
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(LayaApiResponse.class)
                .flatMap(response -> {
                    if (response == null
                            || response.answers() == null
                            || response.answers().isEmpty()) {
                        return Mono.error(new IllegalStateException("Respuesta vacía de Laya"));
                    }
                    return Mono.just(mapearRespuesta(ticketId, texto, response));
                });
    }

    private DecisionDocument mapearRespuesta(Long ticketId, String texto, LayaApiResponse response) {
        LayaAnswerDto catAnswer = response.porNombre("categoria");
        LayaAnswerDto urgAnswer = response.porNombre("urgencia");

        if (catAnswer == null || urgAnswer == null) {
            log.warn("Laya no devolvió categoria/urgencia para ticketId={}", ticketId);
            return construirFallback(ticketId, texto);
        }

        CategoriaTicket categoria = CategoriaTicket.desdeTexto(catAnswer.choice());
        if (categoria == null) {
            log.warn("Categoría no reconocida '{}' para ticketId={}", catAnswer.choice(), ticketId);
            categoria = CATEGORIA_FALLBACK;
        }

        UrgenciaTicket urgencia = (urgAnswer.score() == null)
                ? URGENCIA_FALLBACK
                : UrgenciaTicket.desdeScoreLaya(urgAnswer.score());

        Double probabilidad = catAnswer.confidence() == null
                ? 0.0
                : catAnswer.confidence().doubleValue();

        return DecisionDocument.builder()
                .ticketId(ticketId)
                .categoria(CategoriaTO.valueOf(categoria.name()))
                .urgencia(urgencia.getValor())
                .probabilidad(probabilidad)
                .fechaDecision(LocalDateTime.now())
                .contexto(texto)
                .build();
    }

    private DecisionDocument construirFallback(Long ticketId, String texto) {
        return DecisionDocument.builder()
                .ticketId(ticketId)
                .categoria(CategoriaTO.valueOf(CATEGORIA_FALLBACK.name()))
                .urgencia(URGENCIA_FALLBACK.getValor())
                .probabilidad(0.0)
                .fechaDecision(LocalDateTime.now())
                .contexto(texto)
                .build();
    }

    /**
     * Solo se reintentan errores transitorios:
     *  - 5xx del servidor (Laya caído, timeout interno, etc.)
     *  - Fallos de conexión (DNS, connect refused, etc.)
     *  - Timeouts de lectura/escritura
     *
     * NO se reintentan 4xx: son deterministas (payload mal, endpoint mal, auth).
     */
    private boolean esErrorReintentable(Throwable t) {
        if (t instanceof WebClientResponseException wcre) {
            return wcre.getStatusCode().is5xxServerError();
        }
        return t instanceof WebClientRequestException
                || t instanceof TimeoutException;
    }
}