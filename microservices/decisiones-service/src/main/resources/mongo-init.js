// mongo-init.js
// 1. Seleccionar (o crear) la base de datos 'decision_db'
db = db.getSiblingDB('decision_db');

// 3. Crear la colección 'decisiones' de forma explícita
db.createCollection('decisiones');

// 4. Crear los índices para optimizar las consultas
// Índice único para evitar decisiones duplicadas para un mismo ticket (opcional pero recomendado)
db.decisiones.createIndex(
    { ticketId: 1 },
    { unique: true, name: 'idx_ticket_id_unique' }
);

// Índice para consultas por fecha
db.decisiones.createIndex(
    { fechaDecision: -1 },
    { name: 'idx_fecha_decision' }
);

// Índice compuesto para análisis por categoría y urgencia
db.decisiones.createIndex(
    { categoria: 1, urgencia: -1 },
    { name: 'idx_categoria_urgencia' }
);

// 5. (Opcional) Insertar un documento de ejemplo para verificar el funcionamiento
db.decisiones.insertOne({
    ticketId: NumberLong("9999"),
    categoria: 'soporte',
    urgencia: 3,
    probabilidad: 0.95,
    fechaDecision: new Date(),
    textoOriginal: 'Ticket de prueba de inicialización'
});

print('✅ Inicialización de decision_db completada.');