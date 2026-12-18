package com.decisiones.service.domain.valueobject;

/**
 * Categorías posibles asignadas a un ticket por el motor de decisiones (IA).
 * Cada categoría tiene:
 * - {@code valor}: forma persistida en PostgreSQL/MongoDB ("soporte",
 * "facturacion"...).
 * - {@code descripcion}: explicación semántica enviada a Laya para que distinga
 * categorías.
 */
public enum CategoriaTicket {

    SOPORTE("soporte",
            "Problemas técnicos, incidencias de uso o consultas sobre el producto."),

    VENTAS("ventas",
            "Solicitudes de compra, cotizaciones o información comercial."),

    FACTURACION("facturacion",
            "Dudas sobre cargos, pagos, facturas o reembolsos."),

    INFORMATICA("informatica",
            "Problemas de infraestructura, redes, acceso a sistemas o hardware.");

    private final String valor;
    private final String descripcion;

    CategoriaTicket(String valor, String descripcion) {
        this.valor = valor;
        this.descripcion = descripcion;
    }

    /** Valor en minúsculas que se persiste y se intercambia en JSON/GraphQL. */
    public String getValor() {
        return valor;
    }

    /** Descripción semántica usada como 'criteria' en las preguntas a Laya. */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Convierte un texto (típicamente la respuesta de la IA) al enum
     * correspondiente. Acepta mayúsculas/minúsculas y espacios extra.
     * Devuelve null si no hay match.
     */
    public static CategoriaTicket desdeTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String normalizado = texto.trim().toLowerCase();
        for (CategoriaTicket c : values()) {
            if (c.valor.equals(normalizado) || c.name().equalsIgnoreCase(normalizado)) {
                return c;
            }
        }
        return null;
    }
}