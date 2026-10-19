package com.decisiones.service.domain.valueobject;

/**
 * Niveles de urgencia asignados a un ticket por el motor de decisiones (IA).
 * Cada nivel tiene:
 * - {@code valor}: entero 1-5 persistido en PostgreSQL (columna SMALLINT).
 * - {@code descripcion}: texto enviado a Laya como criterio de la pregunta
 * 'score'.
 *
 * El orden de las constantes es CRÍTICO: Laya devuelve un score como media
 * ponderada de los índices [0, n-1], y ese índice se mapea al enum mediante
 * {@link #desdeScoreLaya(double)}.
 */
public enum UrgenciaTicket {

    NIVEL_1(1, "Nivel 1: Consulta informativa, puede esperar días."),
    NIVEL_2(2, "Nivel 2: Importante pero no bloqueante, puede esperar horas."),
    NIVEL_3(3, "Nivel 3: Bloquea parcialmente, requiere atención el mismo día."),
    NIVEL_4(4, "Nivel 4: Bloquea totalmente la operación, requiere atención inmediata."),
    NIVEL_5(5, "Nivel 5: Crisis crítica, pérdida de datos o servicio caído por completo.");

    private final int valor;
    private final String descripcion;

    UrgenciaTicket(int valor, String descripcion) {
        this.valor = valor;
        this.descripcion = descripcion;
    }

    /** Valor 1-5 que se persiste en PostgreSQL. */
    public int getValor() {
        return valor;
    }

    /**
     * Descripción semántica usada como 'criteria' en la pregunta 'score' de Laya.
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Convierte el score devuelto por Laya (double en [0, n-1], donde n = 5)
     * al enum correspondiente.
     * Ej: score 3.1 -> índice 3 -> NIVEL_4 (valor 4).
     */
    public static UrgenciaTicket desdeScoreLaya(double score) {
        int indice = (int) Math.round(score); // [0, 4]
        int indiceAcotado = Math.max(0, Math.min(indice, values().length - 1));
        return values()[indiceAcotado];
    }

    /**
     * Convierte el valor 1-5 (por ejemplo, desde la BD o desde un JSON) al enum.
     */
    public static UrgenciaTicket desdeValor(int valor) {
        for (UrgenciaTicket u : values()) {
            if (u.valor == valor) {
                return u;
            }
        }
        return null;
    }
}