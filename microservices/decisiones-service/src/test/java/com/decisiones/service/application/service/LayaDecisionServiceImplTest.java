package com.decisiones.service.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import com.decisiones.service.application.utils.LayaQuestionFactory;
import com.decisiones.service.domain.model.DecisionDocument;
import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;
import com.sun.net.httpserver.HttpServer;

import reactor.test.StepVerifier;

class LayaDecisionServiceImplTest {

    private HttpServer server;
    private final AtomicInteger llamadas = new AtomicInteger();
    private volatile int status = 200;
    private volatile String body = "{}";

    private LayaDecisionServiceImpl service;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/v1/decide", exchange -> {
            llamadas.incrementAndGet();
            exchange.getRequestBody().readAllBytes();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (var os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();

        int port = server.getAddress().getPort();
        LayaQuestionFactory factory = mock(LayaQuestionFactory.class);
        when(factory.construir()).thenReturn(Map.of());

        service = new LayaDecisionServiceImpl(
                factory,
                WebClient.builder(),
                "http://localhost:" + port);
    }

    @AfterEach
    void tearDown() {
        if (server != null)
            server.stop(0);
    }

    // =========================================================
    // Fallback por texto vacío — sin llamada HTTP
    // =========================================================

    @Test
    void decidir_textoNulo_devuelveFallbackSinLlamar() {
        StepVerifier.create(service.decidir(1L, null))
                .assertNext(this::assertFallback)
                .verifyComplete();

        assertThat(llamadas.get()).isZero();
    }

    @Test
    void decidir_textoBlanco_devuelveFallbackSinLlamar() {
        StepVerifier.create(service.decidir(1L, "   "))
                .assertNext(this::assertFallback)
                .verifyComplete();

        assertThat(llamadas.get()).isZero();
    }

    // =========================================================
    // Respuesta válida — answers es un MAP indexado por nombre
    // =========================================================

    @Test
    void decidir_respuestaValida_mapeaCategoriaUrgenciaYProbabilidad() {
        status = 200;
        body = """
                {
                  "api_version": "1",
                  "request_id": "ticket-42",
                  "answers": {
                    "categoria": {"choice":"SOPORTE","confidence":0.9},
                    "urgencia":  {"score":3}
                  }
                }
                """;

        StepVerifier.create(service.decidir(42L, "no puedo entrar"))
                .assertNext(doc -> {
                    assertThat(doc.getTicketId()).isEqualTo(42L);
                    assertThat(doc.getContexto()).isEqualTo("no puedo entrar");
                    assertThat(doc.getCategoria()).isEqualTo(CategoriaTicket.desdeTexto("SOPORTE"));
                    assertThat(doc.getUrgencia()).isNotNull();
                    assertThat(doc.getProbabilidad()).isEqualTo(0.9);
                    assertThat(doc.getFechaDecision()).isNotNull();
                })
                .verifyComplete();

        assertThat(llamadas.get()).isEqualTo(1);
    }

    @Test
    void decidir_categoriaDesconocida_usaFallbackDeCategoria() {
        status = 200;
        body = """
                {
                  "answers": {
                    "categoria": {"choice":"NO_EXISTE","confidence":0.5},
                    "urgencia":  {"score":2}
                  }
                }
                """;

        StepVerifier.create(service.decidir(7L, "texto"))
                .assertNext(doc -> {
                    assertThat(doc.getCategoria()).isEqualTo(CategoriaTicket.SOPORTE);
                    assertThat(doc.getProbabilidad()).isEqualTo(0.5);
                    assertThat(doc.getUrgencia()).isNotNull();
                })
                .verifyComplete();
    }

    @Test
    void decidir_scoreUrgenciaNulo_usaUrgenciaFallback() {
        status = 200;
        body = """
                {
                  "answers": {
                    "categoria": {"choice":"SOPORTE","confidence":0.7},
                    "urgencia":  {}
                  }
                }
                """;

        StepVerifier.create(service.decidir(9L, "texto"))
                .assertNext(doc -> {
                    assertThat(doc.getCategoria()).isEqualTo(CategoriaTicket.SOPORTE);
                    assertThat(doc.getUrgencia()).isEqualTo(UrgenciaTicket.NIVEL_3);
                    assertThat(doc.getProbabilidad()).isEqualTo(0.7);
                })
                .verifyComplete();
    }

    // =========================================================
    // Respuestas inválidas → fallback
    // =========================================================

    @Test
    void decidir_sinAnswers_devuelveFallback() {
        status = 200;
        body = "{\"answers\":{}}";

        StepVerifier.create(service.decidir(3L, "texto"))
                .assertNext(this::assertFallback)
                .verifyComplete();

        assertThat(llamadas.get()).isEqualTo(1);
    }

    @Test
    void decidir_sinCategoriaNiUrgencia_devuelveFallback() {
        status = 200;
        body = """
                {"answers":{"otra":{"choice":"X"}}}
                """;

        StepVerifier.create(service.decidir(4L, "texto"))
                .assertNext(this::assertFallback)
                .verifyComplete();
    }

    @Test
    void decidir_http400_devuelveFallbackSinReintentar() {
        status = 400;
        body = "{\"error\":\"bad request\"}";

        StepVerifier.create(service.decidir(5L, "texto"))
                .assertNext(this::assertFallback)
                .verifyComplete();

        // 4xx no es reintentable → una sola llamada
        assertThat(llamadas.get()).isEqualTo(1);
    }

    @Test
    void decidir_http500_reintentaYDevuelveFallback() {
        status = 500;
        body = "{\"error\":\"boom\"}";

        // block(Duration) fuerza timeout en el test si el retry se cuelga
        DecisionDocument resultado = service.decidir(6L, "texto")
                .block(Duration.ofSeconds(10));

        assertThat(resultado).isNotNull();
        assertFallback(resultado);

        // El intento original + al menos 1 retry
        assertThat(llamadas.get()).isGreaterThanOrEqualTo(2);
    }

    // =========================================================
    // helper
    // =========================================================

    private void assertFallback(DecisionDocument doc) {
        assertThat(doc.getCategoria()).isEqualTo(CategoriaTicket.SOPORTE);
        assertThat(doc.getUrgencia()).isEqualTo(UrgenciaTicket.NIVEL_3);
        assertThat(doc.getProbabilidad()).isEqualTo(0.0);
        assertThat(doc.getFechaDecision()).isNotNull();
    }
}