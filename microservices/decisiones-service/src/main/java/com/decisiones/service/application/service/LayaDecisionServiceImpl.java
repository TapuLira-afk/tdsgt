package com.decisiones.service.application.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.decisiones.service.application.usecases.LayaDecisionService;
import com.decisiones.service.application.utils.LayaQuestionFactory;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.decisiones.service.infrastructure.adapter.dto.in.LayaAnswerDto;
import com.decisiones.service.infrastructure.adapter.dto.in.LayaApiResponse;

import io.netty.channel.ChannelOption;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import reactor.util.retry.Retry;

/**
 * Cliente del motor de decisión Laya.
 *
 * <p>
 * Si Laya no responde o devuelve una respuesta inválida se aplica un
 * fallback determinista, de forma que el flujo nunca se queda bloqueado.
 * </p>
 */
@Service
public class LayaDecisionServiceImpl implements LayaDecisionService {

    private static final Logger log = LoggerFactory.getLogger(LayaDecisionServiceImpl.class);

    private static final CategoriaTicket CATEGORIA_FALLBACK = CategoriaTicket.SOPORTE;
    private static final UrgenciaTicket URGENCIA_FALLBACK = UrgenciaTicket.NIVEL_3;
    private static final Duration TIMEOUT_LLAMADA = Duration.ofSeconds(60);

    private final LayaQuestionFactory questionFactory;
    private final WebClient webClient;
    private final Retry retrySpec;

    public LayaDecisionServiceImpl(
            LayaQuestionFactory questionFactory,
            WebClient.Builder webClientBuilder,
            @Value("${laya.base-url:http://laya:8765}") String baseUrl) {

        this.questionFactory = questionFactory;

        log.info("LayaDecisionService inicializado con base-url = {}", baseUrl);

        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofSeconds(
                        120))
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 3_000);

        this.webClient = webClientBuilder
                .baseUrl(baseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();

        this.retrySpec = Retry.backoff(2, Duration.ofMillis(500))
                .maxBackoff(Duration.ofSeconds(5))
                .filter(this::esErrorReintentable);
    }

    @Override
    public Mono<DecisionDocument> decidir(Long ticketId, String texto) {
        if (texto == null || texto.isBlank()) {
            log.warn("Texto vacío para el ticket {}, se usa el fallback", ticketId);
            return Mono.just(construirFallback(ticketId, texto));
        }

        return llamarLaya(ticketId, texto)
                .timeout(TIMEOUT_LLAMADA)
                .retryWhen(retrySpec)
                .onErrorResume(error -> {
                    log.error("Laya falló para el ticket {}: {}", ticketId, error.getMessage());
                    return Mono.just(construirFallback(ticketId, texto));
                });
    }

    private Mono<DecisionDocument> llamarLaya(Long ticketId, String texto) {
        // Contrato real de Laya: POST /v1/decide con {api_version, request_id, state,
        // questions}
        Map<String, Object> state = Map.of(
                "subject", "Ticket " + ticketId,
                "body", texto);

        Map<String, Object> payload = Map.of(
                "api_version", "1",
                "request_id", "ticket-" + ticketId,
                "state", state,
                "questions", questionFactory.construir());

        return webClient.post()
                .uri("/v1/decide")
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(LayaApiResponse.class)
                .flatMap(response -> {
                    if (response == null || response.answers() == null || response.answers().isEmpty()) {
                        return Mono.error(new IllegalStateException("Respuesta vacía de Laya"));
                    }
                    return Mono.just(mapearRespuesta(ticketId, texto, response));
                });
    }

    private DecisionDocument mapearRespuesta(Long ticketId, String texto, LayaApiResponse response) {
        LayaAnswerDto categoriaAnswer = response.porNombre("categoria");
        LayaAnswerDto urgenciaAnswer = response.porNombre("urgencia");

        if (categoriaAnswer == null || urgenciaAnswer == null) {
            log.warn("Laya no devolvió categoria/urgencia para el ticket {}, se usa el fallback", ticketId);
            return construirFallback(ticketId, texto);
        }

        CategoriaTicket categoria = CategoriaTicket.desdeTexto(categoriaAnswer.choice());
        if (categoria == null) {
            log.warn("Categoría '{}' no reconocida para el ticket {}", categoriaAnswer.choice(), ticketId);
            categoria = CATEGORIA_FALLBACK;
        }

        UrgenciaTicket urgencia = urgenciaAnswer.score() == null
                ? URGENCIA_FALLBACK
                : UrgenciaTicket.desdeScoreLaya(urgenciaAnswer.score());

        double probabilidad = categoriaAnswer.confidence() == null
                ? 0.0
                : categoriaAnswer.confidence().doubleValue();

        return DecisionDocument.builder()
                .ticketId(ticketId)
                .categoria(categoria)
                .urgencia(urgencia)
                .probabilidad(probabilidad)
                .fechaDecision(LocalDateTime.now())
                .contexto(texto)
                .build();
    }

    private DecisionDocument construirFallback(Long ticketId, String texto) {
        return DecisionDocument.builder()
                .ticketId(ticketId)
                .categoria(CATEGORIA_FALLBACK)
                .urgencia(URGENCIA_FALLBACK)
                .probabilidad(0.0)
                .fechaDecision(LocalDateTime.now())
                .contexto(texto)
                .build();
    }

    private boolean esErrorReintentable(Throwable throwable) {
        if (throwable instanceof WebClientResponseException response) {
            return response.getStatusCode().is5xxServerError();
        }

        return throwable instanceof WebClientRequestException;
    }
}
