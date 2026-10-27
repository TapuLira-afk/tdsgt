// mongo-init.js
db = db.getSiblingDB('decision_db');

// Colección explícita
db.createCollection('decisiones');

// Índices
db.decisiones.createIndex(
    { ticketId: 1 },
    { unique: true, name: 'idx_ticket_id_unique' }
);

db.decisiones.createIndex(
    { fechaDecision: -1 },
    { name: 'idx_fecha_decision' }
);

db.decisiones.createIndex(
    { categoria: 1, urgencia: -1 },
    { name: 'idx_categoria_urgencia' }
);

// Documento de ejemplo — alineado con DecisionDocument
db.decisiones.insertOne({
    ticketId: NumberLong("9999"),
    categoria: 'SOPORTE',           // ✅ enum name, no lowercase
    urgencia: 3,
    probabilidad: 0.95,
    fechaDecision: new Date(),
    contexto: 'Ticket de prueba de inicialización'   // ✅ campo correcto
});

print('✅ Inicialización de decision_db completada.');