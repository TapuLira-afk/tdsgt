package com.decisiones.service.application.utils;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.decisiones.service.domain.valueobject.CategoriaTicket;
import com.decisiones.service.domain.valueobject.UrgenciaTicket;

@Component
public class LayaQuestionFactory {

    private static final Map<String, String> CATEGORIAS_CRITERIA;

    static {
        Map<String, String> tmp = new LinkedHashMap<>();
        for (CategoriaTicket c : CategoriaTicket.values()) {
            String prev = tmp.put(c.name(), c.getDescripcion());
            if (prev != null) {
                throw new IllegalStateException(
                        "CategoriaTicket con name() duplicado: " + c.name());
            }
        }
        CATEGORIAS_CRITERIA = Collections.unmodifiableMap(tmp);
    }

    private static final List<String> URGENCIA_CRITERIA = List.copyOf(java.util.Arrays.stream(UrgenciaTicket.values())
            .map(UrgenciaTicket::getDescripcion)
            .toList());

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