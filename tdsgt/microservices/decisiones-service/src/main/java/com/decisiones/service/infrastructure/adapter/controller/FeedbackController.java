package com.decisiones.service.infrastructure.adapter.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.decisiones.service.application.usecases.FeedbackService;
import com.decisiones.service.domain.model.DecisionFeedback;
import com.decisiones.service.infrastructure.adapter.dto.in.DecisionFeedbackRequest;

import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api/decisions")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    @PostMapping("/{eventId}/feedback")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<DecisionFeedback> registrar(
            @PathVariable UUID eventId,
            @Valid @RequestBody DecisionFeedbackRequest request) {
        return feedbackService.registrar(eventId, request);
    }
}