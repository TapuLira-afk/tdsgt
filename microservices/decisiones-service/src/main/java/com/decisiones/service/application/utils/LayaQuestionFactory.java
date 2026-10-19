package com.decisiones.service.application.utils;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;

@Component
public class LayaQuestionFactory {

    /** Categorías -> descripción, generado desde el enum (orden natural). */
    private static final Map<String, String> CATEGORIAS_CRITERIA = Arrays.stream(CategoriaTicket.values())
            .collect(Collectors.toMap(
                    CategoriaTicket::getValor,
                    CategoriaTicket::getDescripcion,
                    (a, b) -> a,
                    LinkedHashMap::new));

    /**
     * Niveles de urgencia ordenados de menor a mayor (índice 0 = menor urgencia).
     */
    private static final List<String> URGENCIA_CRITERIA = Arrays.stream(UrgenciaTicket.values())
            .map(UrgenciaTicket::getDescripcion)
            .toList();

    public Map<String, Object> construir() {
        Map<String, Object> questions = new LinkedHashMap<>();

        // 1. Pregunta de categoría (choice)
        Map<String, Object> categoria = new LinkedHashMap<>();
        categoria.put("type", "choice");
        categoria.put("instructions", "¿A qué departamento corresponde este ticket?");
        categoria.put("criteria", CATEGORIAS_CRITERIA);
        questions.put("categoria", categoria);

        // 2. Pregunta de urgencia (score) — criterios desde el enum
        Map<String, Object> urgencia = new LinkedHashMap<>();
        urgencia.put("type", "score");
        urgencia.put("instructions", "¿Qué nivel de urgencia tiene este ticket?");
        urgencia.put("criteria", URGENCIA_CRITERIA);
        questions.put("urgencia", urgencia);

        return questions;
    }
}