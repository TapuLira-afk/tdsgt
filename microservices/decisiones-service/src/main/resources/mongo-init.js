// mongo-init.js
db = db.getSiblingDB('decision_db');

// Colección explícita
db.createCollection('decisiones');

// Índices. OJO: los de ticketId y codigo los crea Spring (@Indexed); si se
// declaran aquí con otro nombre, auto-index-creation falla al arrancar con
// IndexOptionsConflict ('Index already exists with a different name').
db.decisiones.createIndex(
    { fechaDecision: -1 },
    { name: 'idx_fecha_decision' }
);

db.decisiones.createIndex(
    { categoria: 1, urgencia: -1 },
    { name: 'idx_categoria_urgencia' }
);

// Sin datos de ejemplo: un documento con esquema antiguo (_id ObjectId,
// urgencia numérica) rompía la deserialización de DecisionDocument y hacía
// fallar /api/decisions y GraphQL. Las decisiones las crea el propio servicio.
print('✅ Inicialización de decision_db completada.');