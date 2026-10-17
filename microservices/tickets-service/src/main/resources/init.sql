-- ============================================================
-- Base de datos: tickets_db
-- Motor: PostgreSQL 16
-- ============================================================

-- ============================================================
-- Tabla principal: tickets
-- ============================================================
CREATE TABLE tickets (
    id                  BIGSERIAL PRIMARY KEY,
    codigo              VARCHAR(20) NOT NULL,
    titulo              VARCHAR(200) NOT NULL,
    descripcion         TEXT NOT NULL,
    categoria           VARCHAR(50),
    urgencia            SMALLINT CHECK (urgencia BETWEEN 1 AND 5),
    probabilidad        NUMERIC(5,4) CHECK (probabilidad BETWEEN 0 AND 1),
    estado              VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE'
                        CHECK (estado IN ('PENDIENTE', 'PROCESADO', 'ERROR', 'ELIMINADO')),
    decision_id         VARCHAR(36),
    fecha_creacion      TIMESTAMPTZ NOT NULL DEFAULT now(),
    fecha_actualizacion TIMESTAMPTZ NOT NULL DEFAULT now(),
    fecha_procesado     TIMESTAMPTZ,
    deleted_at          TIMESTAMPTZ,
    deleted_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);
COMMENT ON TABLE  tickets IS 'Tickets de soporte creados por los usuarios';
COMMENT ON COLUMN tickets.titulo IS 'Resumen corto del ticket';
COMMENT ON COLUMN tickets.descripcion IS 'Detalle completo del problema o solicitud';
COMMENT ON COLUMN tickets.categoria IS 'Categoría asignada por la IA (soporte, ventas, facturación...)';
COMMENT ON COLUMN tickets.urgencia IS 'Nivel de urgencia 1-5 asignado por la IA';
COMMENT ON COLUMN tickets.probabilidad IS 'Confianza de la decisión de la IA (0.0 - 1.0)';
COMMENT ON COLUMN tickets.estado IS 'PENDIENTE | PROCESADO | ERROR | ELIMINADO';
COMMENT ON COLUMN tickets.decision_id IS 'Referencia al documento Decision en MongoDB';
COMMENT ON COLUMN tickets.deleted_at IS 'Soft delete: NULL = activo, fecha = eliminado lógicamente';
COMMENT ON COLUMN tickets.deleted_by IS 'Usuario/servicio que solicitó la eliminación';

-- ============================================================
-- Índices sobre tickets
-- ============================================================
CREATE UNIQUE INDEX idx_tickets_codigo
    ON tickets (codigo);

CREATE INDEX idx_tickets_estado_fecha
    ON tickets (estado, fecha_creacion);

CREATE INDEX idx_tickets_categoria_urgencia
    ON tickets (categoria, urgencia);

CREATE INDEX idx_tickets_decision_id
    ON tickets (decision_id)
    WHERE decision_id IS NOT NULL;

-- Índice parcial: acelera los listados que excluyen los eliminados
CREATE INDEX idx_tickets_activos
    ON tickets (fecha_creacion)
    WHERE deleted_at IS NULL;

-- ============================================================
-- Secuencias
-- ============================================================
CREATE SEQUENCE ticket_codigo_seq START 1;

-- ============================================================
-- Tabla de historial: ticket_historial
--   ON DELETE RESTRICT: nunca se propaga el borrado del ticket
-- ============================================================
CREATE TABLE ticket_historial (
    id                  BIGSERIAL PRIMARY KEY,
    ticket_id           BIGINT NOT NULL
                        REFERENCES tickets(id) ON DELETE RESTRICT,
    estado_anterior     VARCHAR(20),
    estado_nuevo        VARCHAR(20) NOT NULL,
    categoria_anterior  VARCHAR(50),
    categoria_nueva     VARCHAR(50),
    urgencia_anterior   SMALLINT,
    urgencia_nueva      SMALLINT,
    origen              VARCHAR(30) NOT NULL
                        CHECK (origen IN ('CREACION', 'DECISION', 'MANUAL')),
    fecha_cambio        TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE ticket_historial IS 'Trazabilidad de cambios de estado y clasificación';

CREATE INDEX idx_ticket_historial_ticket
    ON ticket_historial (ticket_id, fecha_cambio);

-- ============================================================
-- Tabla outbox: outbox_event (patrón Transactional Outbox)
-- ============================================================
CREATE TABLE outbox_event (
    id              UUID PRIMARY KEY,
    aggregate_type  VARCHAR(50) NOT NULL,
    aggregate_id    BIGINT NOT NULL,
    event_type      VARCHAR(50) NOT NULL,
    payload         JSONB NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE'
                    CHECK (status IN ('PENDIENTE', 'PUBLICADO', 'ERROR')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ,
    error_message   TEXT
);

COMMENT ON TABLE outbox_event IS 'Eventos pendientes de publicar en Kafka (outbox pattern)';

CREATE INDEX idx_outbox_status_created
    ON outbox_event (status, created_at);

CREATE INDEX idx_outbox_aggregate
    ON outbox_event (aggregate_type, aggregate_id);

-- ============================================================
-- Tabla opcional: processed_events (idempotencia de consumers)
-- ============================================================
CREATE TABLE processed_events (
    id              BIGSERIAL PRIMARY KEY,
    event_id        UUID NOT NULL,
    consumer_group  VARCHAR(100) NOT NULL,
    processed_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_processed_event UNIQUE (event_id, consumer_group)
);

COMMENT ON TABLE processed_events IS 'Registro de eventos ya procesados para idempotencia';

CREATE INDEX idx_processed_events_group
    ON processed_events (consumer_group, processed_at);