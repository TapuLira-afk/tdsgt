package com.decisiones.service.infrastructure.adapter.advice;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.support.WebExchangeBindException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    // =========================================================
    // manejarValidacion(WebExchangeBindException)
    // =========================================================

    @Test
    void manejarValidacion_extraeTodosLosFieldErrors() throws Exception {
        BeanPropertyBindingResult br = new BeanPropertyBindingResult(
                new Object(), "analizarRequest");
        br.addError(new FieldError("analizarRequest", "ticketId", "es obligatorio"));
        br.addError(new FieldError("analizarRequest", "texto", "no puede estar vacío"));

        WebExchangeBindException ex = new WebExchangeBindException(parametro(), br);

        ResponseEntity<Map<String, Object>> resp = handler.manejarValidacion(ex);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        Map<String, Object> body = resp.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("status")).isEqualTo(400);
        assertThat(body.get("message")).isEqualTo("Error de validación");
        assertThat(body.get("timestamp")).isInstanceOf(String.class);

        @SuppressWarnings("unchecked")
        Map<String, String> detalles = (Map<String, String>) body.get("details");
        assertThat(detalles)
                .hasSize(2)
                .containsEntry("ticketId", "es obligatorio")
                .containsEntry("texto", "no puede estar vacío");
        // LinkedHashMap → orden de inserción preservado
        assertThat(detalles.keySet()).containsExactly("ticketId", "texto");
    }

    @Test
    void manejarValidacion_soloErroresGlobales_devuelveDetallesVacios() throws Exception {
        BeanPropertyBindingResult br = new BeanPropertyBindingResult(
                new Object(), "body");
        // Un error global (no de campo) para que WebExchangeBindException no se queje
        br.addError(new ObjectError("body", "error global"));

        WebExchangeBindException ex = new WebExchangeBindException(parametro(), br);

        ResponseEntity<Map<String, Object>> resp = handler.manejarValidacion(ex);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        @SuppressWarnings("unchecked")
        Map<String, String> detalles = (Map<String, String>) resp.getBody().get("details");
        assertThat(detalles).isEmpty();
    }

    // =========================================================
    // manejarArgumento(IllegalArgumentException) → 400
    // =========================================================

    @Test
    void manejarArgumento_devuelve400ConMensajeYDetallesVacios() {
        ResponseEntity<Map<String, Object>> resp = handler.manejarArgumento(
                new IllegalArgumentException("eventId no es un UUID válido"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        Map<String, Object> body = resp.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("status")).isEqualTo(400);
        assertThat(body.get("message")).isEqualTo("eventId no es un UUID válido");
        @SuppressWarnings("unchecked")
        Map<String, String> detalles = (Map<String, String>) body.get("details");
        assertThat(detalles).isEmpty();
    }

    // =========================================================
    // manejarEstado(IllegalStateException) → 409
    // =========================================================

    @Test
    void manejarEstado_devuelve409ConMensaje() {
        ResponseEntity<Map<String, Object>> resp = handler.manejarEstado(
                new IllegalStateException("El ticket ya tiene una decisión registrada"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        Map<String, Object> body = resp.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("status")).isEqualTo(409);
        assertThat(body.get("message")).isEqualTo("El ticket ya tiene una decisión registrada");
    }

    // =========================================================
    // manejarGenerico(Exception) → 500
    // =========================================================

    @Test
    void manejarGenerico_devuelve500ConMensajeConcatenado() {
        ResponseEntity<Map<String, Object>> resp = handler.manejarGenerico(
                new RuntimeException("boom"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        Map<String, Object> body = resp.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("status")).isEqualTo(500);
        assertThat(body.get("message")).isEqualTo("Error inesperado: boom");
    }

    @Test
    void manejarGenerico_excepcionSinMensaje_concatenanull() {
        ResponseEntity<Map<String, Object>> resp = handler.manejarGenerico(new RuntimeException());

        assertThat(resp.getBody().get("message")).isEqualTo("Error inesperado: null");
    }

    // =========================================================
    // Contrato común a todos los handlers
    // =========================================================

    @Test
    void todosLosHandlers_timestampEsIso8601Parseable() {
        ResponseEntity<Map<String, Object>> resp = handler.manejarArgumento(
                new IllegalArgumentException("x"));

        String ts = (String) resp.getBody().get("timestamp");
        // Instant.parse falla si no es ISO-8601
        assertThat(Instant.parse(ts)).isNotNull();
    }

    // =========================================================
    // helpers
    // =========================================================

    /**
     * WebExchangeBindException exige un MethodParameter no nulo.
     * Usamos un método real del JDK para evitar mocks que fallen en
     * el constructor interno (que envuelve el parámetro en otro MethodParameter).
     */
    private MethodParameter parametro() throws Exception {
        return new MethodParameter(String.class.getMethod("substring", int.class), 0);
    }
}