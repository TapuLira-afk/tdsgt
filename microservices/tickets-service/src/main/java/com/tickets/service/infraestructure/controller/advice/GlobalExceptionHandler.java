package com.tickets.service.infraestructure.controller.advice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.tickets.service.infraestructure.adapters.dto.in.ApiRestError;

import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

        // --- VALIDACIÓN DE @Valid ---
        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiRestError> handleValidation(
                        MethodArgumentNotValidException ex, HttpServletRequest request) {

                Map<String, String> errors = ex.getBindingResult().getFieldErrors()
                                .stream()
                                .filter(Objects::nonNull)
                                .collect(Collectors.toMap(
                                                fe -> fe.getField(),
                                                fe -> fe.getDefaultMessage() != null ? fe.getDefaultMessage()
                                                                : "invalid",
                                                (a, b) -> a,
                                                LinkedHashMap::new));

                log.warn("Validation failed for {}: {}", request.getRequestURI(), errors);

                return ResponseEntity.badRequest().body(new ApiRestError(
                                Instant.now(),
                                HttpStatus.BAD_REQUEST.value(),
                                "Validation failed",
                                request.getRequestURI(),
                                errors));
        }

        // --- REGLA DE NEGOCIO VIOLADA ---
        @ExceptionHandler(IllegalStateException.class)
        public ResponseEntity<ApiRestError> handleIllegalState(
                        IllegalStateException ex, HttpServletRequest request) {

                log.warn("Business rule violation at {}: {}", request.getRequestURI(), ex.getMessage());

                return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiRestError(
                                Instant.now(),
                                HttpStatus.CONFLICT.value(),
                                ex.getMessage(),
                                request.getRequestURI(),
                                Map.of("error", ex.getMessage())));
        }

        // --- ARGUMENTO INVÁLIDO (parámetros mal, sort injection, etc.) ---
        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ApiRestError> handleIllegalArgument(
                        IllegalArgumentException ex, HttpServletRequest request) {

                log.warn("Invalid argument at {}: {}", request.getRequestURI(), ex.getMessage());

                return ResponseEntity.badRequest().body(new ApiRestError(
                                Instant.now(),
                                HttpStatus.BAD_REQUEST.value(),
                                "Invalid argument",
                                request.getRequestURI(),
                                Map.of("error", ex.getMessage())));
        }

        // --- CONFLICTO DE CONCURRENCIA (ETag / @Version) ---
        @ExceptionHandler(OptimisticLockException.class)
        public ResponseEntity<ApiRestError> handleOptimisticLock(
                        OptimisticLockException ex, HttpServletRequest request) {

                log.warn("Optimistic lock conflict at {}: {}", request.getRequestURI(), ex.getMessage());

                return ResponseEntity.status(HttpStatus.PRECONDITION_FAILED).body(new ApiRestError(
                                Instant.now(),
                                HttpStatus.PRECONDITION_FAILED.value(),
                                "The resource was modified by another user. Please reload and try again.",
                                request.getRequestURI(),
                                Map.of("error", ex.getMessage())));
        }

        // --- RECURSO NO ENCONTRADO ---
        @ExceptionHandler(EntityNotFoundException.class)
        public ResponseEntity<ApiRestError> handleEntityNotFound(
                        EntityNotFoundException ex, HttpServletRequest request) {

                log.warn("Not found at {}: {}", request.getRequestURI(), ex.getMessage());

                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiRestError(
                                Instant.now(),
                                HttpStatus.NOT_FOUND.value(),
                                "Resource not found",
                                request.getRequestURI(),
                                Map.of("error", ex.getMessage())));
        }

        // --- EXCEPCIONES CON CÓDIGO HTTP PERSONALIZADO ---
        @ExceptionHandler(ResponseStatusException.class)
        public ResponseEntity<ApiRestError> handleResponseStatus(
                        ResponseStatusException ex, HttpServletRequest request) {

                HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
                String reason = ex.getReason() != null ? ex.getReason() : status.getReasonPhrase();

                log.warn("HTTP {} at {}: {}", status.value(), request.getRequestURI(), reason);

                return ResponseEntity.status(status).body(new ApiRestError(
                                Instant.now(),
                                status.value(),
                                reason,
                                request.getRequestURI(),
                                Map.of("error", reason)));
        }

        // --- ERROR DE SERIALIZACIÓN JACKSON (payload del outbox, etc.) ---
        @ExceptionHandler(com.fasterxml.jackson.core.JsonProcessingException.class)
        public ResponseEntity<ApiRestError> handleJsonProcessing(
                        com.fasterxml.jackson.core.JsonProcessingException ex, HttpServletRequest request) {

                log.error("JSON processing error at {}: {}", request.getRequestURI(), ex.getMessage(), ex);

                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ApiRestError(
                                Instant.now(),
                                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                "Internal error processing JSON",
                                request.getRequestURI(),
                                Map.of("error", ex.getOriginalMessage())));
        }

        // --- CUALQUIER OTRA EXCEPCIÓN NO MANEJADA ---
        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiRestError> handleGenericException(
                        Exception ex, HttpServletRequest request) {

                log.error("Unhandled exception at {}: {}", request.getRequestURI(), ex.getMessage(), ex);

                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ApiRestError(
                                Instant.now(),
                                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                "Internal server error",
                                request.getRequestURI(),
                                Map.of("error", ex.getMessage() != null ? ex.getMessage() : "unknown")));
        }

        @ExceptionHandler(NoResourceFoundException.class)
        public ResponseEntity<ApiRestError> handleNoResource(
                        NoResourceFoundException ex, HttpServletRequest request) {
                log.warn("Resource not found at {}: {}", request.getRequestURI(), ex.getResourcePath());

                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiRestError(
                                Instant.now(),
                                HttpStatus.NOT_FOUND.value(),
                                "Resource not found",
                                request.getRequestURI(),
                                Map.of("path", ex.getResourcePath() != null ? ex.getResourcePath() : "unknown")));
        }
}