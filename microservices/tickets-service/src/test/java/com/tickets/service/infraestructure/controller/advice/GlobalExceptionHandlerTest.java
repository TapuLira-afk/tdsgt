package com.tickets.service.infraestructure.controller.advice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.tickets.service.infraestructure.adapters.dto.in.ApiRestError;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;

class GlobalExceptionHandlerTest {

    private static final String URI = "/api/tickets/42";

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn(URI);
    }

    // =========================================================
    // MethodArgumentNotValidException → 400
    // =========================================================

    @Test
    void handleValidation_extraeFieldErrorsYDevuelve400() throws Exception {
        BeanPropertyBindingResult br = new BeanPropertyBindingResult(
                new Object(), "ticketRequest");
        br.addError(new FieldError("ticketRequest", "titulo", "no puede estar vacío"));
        br.addError(new FieldError("ticketRequest", "descripcion", "no puede estar vacía"));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parametro(), br);

        ResponseEntity<ApiRestError> resp = handler.handleValidation(ex, request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        ApiRestError body = resp.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(400);
        assertThat(body.message()).isEqualTo("Validation failed");
        assertThat(body.path()).isEqualTo(URI);
        assertThat(body.details())
                .containsEntry("titulo", "no puede estar vacío")
                .containsEntry("descripcion", "no puede estar vacía")
                .hasSize(2);
        // Orden de inserción preservado (LinkedHashMap)
        assertThat(body.details().keySet()).containsExactly("titulo", "descripcion");
        assertThat(body.timestamp()).isBeforeOrEqualTo(Instant.now());
    }

    @Test
    void handleValidation_defaultMessageNulo_usaInvalid() throws Exception {
        BeanPropertyBindingResult br = new BeanPropertyBindingResult(
                new Object(), "body");
        br.addError(new FieldError("body", "campo", null, false, null, null, null));
        // Para que el constructor no falle si no hay field errors
        br.addError(new ObjectError("body", "global"));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parametro(), br);

        ResponseEntity<ApiRestError> resp = handler.handleValidation(ex, request);

        assertThat(resp.getBody().details()).containsEntry("campo", "invalid");
    }

    // =========================================================
    // IllegalStateException → 409
    // =========================================================

    @Test
    void handleIllegalState_devuelve409ConMensaje() {
        ResponseEntity<ApiRestError> resp = handler.handleIllegalState(
                new IllegalStateException("regla violada"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        ApiRestError body = resp.getBody();
        assertThat(body.status()).isEqualTo(409);
        assertThat(body.message()).isEqualTo("regla violada");
        assertThat(body.path()).isEqualTo(URI);
        assertThat(body.details()).containsEntry("error", "regla violada");
    }

    // =========================================================
    // IllegalArgumentException → 400
    // =========================================================

    @Test
    void handleIllegalArgument_devuelve400() {
        ResponseEntity<ApiRestError> resp = handler.handleIllegalArgument(
                new IllegalArgumentException("parámetro malo"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        ApiRestError body = resp.getBody();
        assertThat(body.status()).isEqualTo(400);
        assertThat(body.message()).isEqualTo("Invalid argument");
        assertThat(body.details()).containsEntry("error", "parámetro malo");
    }

    // =========================================================
    // OptimisticLockException → 412
    // =========================================================

    @Test
    void handleOptimisticLock_devuelve412() {
        ResponseEntity<ApiRestError> resp = handler.handleOptimisticLock(
                new OptimisticLockException("modificado"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.PRECONDITION_FAILED);
        ApiRestError body = resp.getBody();
        assertThat(body.status()).isEqualTo(412);
        assertThat(body.message()).contains("modified by another user");
        assertThat(body.details()).containsEntry("error", "modificado");
    }

    // =========================================================
    // EntityNotFoundException → 404
    // =========================================================

    @Test
    void handleEntityNotFound_devuelve404() {
        ResponseEntity<ApiRestError> resp = handler.handleEntityNotFound(
                new EntityNotFoundException("Ticket 42 no encontrado"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        ApiRestError body = resp.getBody();
        assertThat(body.status()).isEqualTo(404);
        assertThat(body.message()).isEqualTo("Resource not found");
        assertThat(body.details()).containsEntry("error", "Ticket 42 no encontrado");
    }

    // =========================================================
    // ResponseStatusException → código del status + reason
    // =========================================================

    @Test
    void handleResponseStatus_respetaStatusCodeYReason() {
        ResponseEntity<ApiRestError> resp = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.FORBIDDEN, "no autorizado"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        ApiRestError body = resp.getBody();
        assertThat(body.status()).isEqualTo(403);
        assertThat(body.message()).isEqualTo("no autorizado");
        assertThat(body.details()).containsEntry("error", "no autorizado");
    }

    @Test
    void handleResponseStatus_sinReason_usaReasonPhraseDelStatus() {
        ResponseEntity<ApiRestError> resp = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.NOT_FOUND), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(resp.getBody().message()).isEqualTo("Not Found");
        assertThat(resp.getBody().details()).containsEntry("error", "Not Found");
    }

    // =========================================================
    // JsonProcessingException → 500
    // =========================================================

    @Test
    void handleJsonProcessing_devuelve500ConOriginalMessage() {
        JsonProcessingException ex = new JsonParseException(null, "JSON roto");

        ResponseEntity<ApiRestError> resp = handler.handleJsonProcessing(ex, request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        ApiRestError body = resp.getBody();
        assertThat(body.status()).isEqualTo(500);
        assertThat(body.message()).isEqualTo("Internal error processing JSON");
        assertThat(body.details()).containsEntry("error", "JSON roto");
    }

    // =========================================================
    // NoResourceFoundException → 404
    // =========================================================

    @Test
    void handleNoResource_devuelve404ConResourcePath() {
        NoResourceFoundException ex = mock(NoResourceFoundException.class);
        when(ex.getResourcePath()).thenReturn("/static/missing.js");
        ResponseEntity<ApiRestError> resp = handler.handleNoResource(ex, request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        ApiRestError body = resp.getBody();
        assertThat(body.status()).isEqualTo(404);
        assertThat(body.message()).isEqualTo("Resource not found");
        assertThat(body.details()).containsEntry("path", "/static/missing.js");
    }

    // =========================================================
    // Exception genérica → 500
    // =========================================================

    @Test
    void handleGenericException_devuelve500ConMensaje() {
        ResponseEntity<ApiRestError> resp = handler.handleGenericException(
                new RuntimeException("boom"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        ApiRestError body = resp.getBody();
        assertThat(body.status()).isEqualTo(500);
        assertThat(body.message()).isEqualTo("Internal server error");
        assertThat(body.details()).containsEntry("error", "boom");
    }

    @Test
    void handleGenericException_sinMensaje_usaUnknown() {
        ResponseEntity<ApiRestError> resp = handler.handleGenericException(
                new RuntimeException(), request);

        assertThat(resp.getBody().details()).containsEntry("error", "unknown");
    }

    // =========================================================
    // Contrato común: timestamp ISO-8601 y path
    // =========================================================

    @Test
    void todosLosHandlers_incluyenPathYTimestampIso() {
        ResponseEntity<ApiRestError> resp = handler.handleIllegalState(
                new IllegalStateException("x"), request);

        assertThat(resp.getBody().path()).isEqualTo(URI);
        // Instant siempre es un timestamp válido
        assertThat(Instant.parse(resp.getBody().timestamp().toString())).isNotNull();
    }

    // =========================================================
    // helper
    // =========================================================

    /**
     * MethodArgumentNotValidException exige un MethodParameter no nulo.
     * Se usa un método real del JDK para tener una instancia válida.
     */
    private MethodParameter parametro() throws Exception {
        return new MethodParameter(String.class.getMethod("substring", int.class), 0);
    }
}
