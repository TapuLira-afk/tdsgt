# 🎫 Trazabilidad de Decisiones en un Sistema de Gestión de Tickets (TDSGT)

> Plataforma de microservicios que **clasifica y prioriza tickets de soporte** mediante un motor de decisiones local (Laya) y registra la vida completa de cada ticket —eventos, decisiones e historial de cambios— como una traza auditable y consultable.

<p align="center">
  <img alt="Java" src="https://img.shields.io/badge/Java-25-orange?style=flat-square&logo=openjdk&logoColor=white">
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring_Boot-4.1.1-6DB33F?style=flat-square&logo=spring&logoColor=white">
  <img alt="Spring Cloud" src="https://img.shields.io/badge/Spring_Cloud-2025.1.3-6DB33F?style=flat-square&logo=spring&logoColor=white">
  <img alt="Apache Kafka" src="https://img.shields.io/badge/Apache_Kafka-4.2.2_KRaft-231F20?style=flat-square&logo=apachekafka&logoColor=white">
  <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql&logoColor=white">
  <img alt="MongoDB" src="https://img.shields.io/badge/MongoDB-8.3-47A248?style=flat-square&logo=mongodb&logoColor=white">
</p>

<p align="center">
  <img alt="Maven" src="https://img.shields.io/badge/Maven-3.9.11-C71A36?style=flat-square&logo=apachemaven&logoColor=white">
  <img alt="Docker" src="https://img.shields.io/badge/Docker-Compose_v2-2496ED?style=flat-square&logo=docker&logoColor=white">
  <img alt="GraphQL" src="https://img.shields.io/badge/GraphQL-E10098?style=flat-square&logo=graphql&logoColor=white">
  <img alt="JUnit 5" src="https://img.shields.io/badge/JUnit-5-25A162?style=flat-square&logo=junit5&logoColor=white">
  <img alt="Testcontainers" src="https://img.shields.io/badge/Testcontainers-2.0.5-2496ED?style=flat-square&logo=testcontainers&logoColor=white">
  <img alt="Angular" src="https://img.shields.io/badge/Angular-22.3-DD0031?style=flat-square&logo=angular&logoColor=white">
  <img alt="Vitest" src="https://img.shields.io/badge/Vitest-4-6E9F18?style=flat-square&logo=vitest&logoColor=white">
</p>

---

## 🧩 Arquitectura

```mermaid
flowchart TB
    subgraph MS["⚙️ Microservicios"]
        T["tickets-service<br/>REST · :8081"]
        D["decisiones-service<br/>GraphQL + REST · :8082"]
    end

    subgraph PERS["🗄️ Persistencia"]
        PG[("PostgreSQL<br/>tickets_bd · :5432")]
        MG[("MongoDB<br/>decision_db · :27017 · rs0")]
    end

    subgraph INFRA["🧠 Motor e Infraestructura"]
        K{{"Apache Kafka (KRaft)<br/>:9092"}}
        L["Laya<br/>Motor IA local · :8765"]
    end

    T -->|JPA| PG
    D -->|Spring Data| MG
    T ==>|produce/consume<br/>tickets.events| K
    D ==>|consume/produce<br/>decision.events| K
    D -->|HTTP| L

    classDef svc fill:#e3f2fd,stroke:#1976d2,color:#0d47a1
    classDef db fill:#e8f5e9,stroke:#388e3c,color:#1b5e20
    classDef infra fill:#fff3e0,stroke:#f57c00,color:#e65100
    class T,D svc
    class PG,MG db
    class K,L infra
```

- **tickets-service** es un API **solo REST**.
- **decisiones-service** expone **GraphQL** (interfaz principal) **y REST** (interfaz secundaria).

---

## 🛠 Stack tecnológico

| Capa | Tecnología | Versión |
| --- | --- | --- |
| Lenguaje | ![Java](https://img.shields.io/badge/-Java_25-orange?style=flat-square&logo=openjdk&logoColor=white) | 25 |
| Framework | ![Spring Boot](https://img.shields.io/badge/-Spring_Boot-6DB33F?style=flat-square&logo=springboot&logoColor=white) | 4.1.1 |
| Cloud | ![Spring Cloud](https://img.shields.io/badge/-Spring_Cloud-6DB33F?style=flat-square&logo=spring&logoColor=white) | 2025.1.3 |
| Broker | ![Kafka](https://img.shields.io/badge/-Kafka_(KRaft)-231F20?style=flat-square&logo=apachekafka&logoColor=white) | 4.2.2 |
| Base SQL | ![PostgreSQL](https://img.shields.io/badge/-PostgreSQL_alpine-4169E1?style=flat-square&logo=postgresql&logoColor=white) | 16 |
| Base NoSQL | ![MongoDB](https://img.shields.io/badge/-MongoDB_rs0-47A248?style=flat-square&logo=mongodb&logoColor=white) | 8.3 |
| Motor de decisiones | `bmw8080/laya-decision-api` | — |
| Build | ![Maven](https://img.shields.io/badge/-Maven_+_wrapper-C71A36?style=flat-square&logo=apachemaven&logoColor=white) | 3.9.11 |
| Contenedores | ![Docker](https://img.shields.io/badge/-Docker_+_Compose-2496ED?style=flat-square&logo=docker&logoColor=white) | — |
| Docs API | ![OpenAPI](https://img.shields.io/badge/-springdoc--openapi-85EA2D?style=flat-square&logo=swagger&logoColor=black) | — |
| Frontend | ![Angular](https://img.shields.io/badge/-Angular_22-DD0031?style=flat-square&logo=angular&logoColor=white) · ![Vitest](https://img.shields.io/badge/-Vitest-6E9F18?style=flat-square) | 22.3 / 4 |
| Mapeo / utils | ![MapStruct](https://img.shields.io/badge/-MapStruct-red?style=flat-square) `1.6.3` · ![Lombok](https://img.shields.io/badge/-Lombok-red?style=flat-square) `1.18.38` | — |
| Tests | ![JUnit](https://img.shields.io/badge/-JUnit_5-25A162?style=flat-square&logo=junit5&logoColor=white) · ![Testcontainers](https://img.shields.io/badge/-Testcontainers-2496ED?style=flat-square&logo=testcontainers&logoColor=white) | 2.0.5 |

---

## 📁 Estructura del proyecto

```text
tdsgt/
├── docker-compose.yml        # Orquestación completa (servicios, Kafka, Laya)
├── .gitlab-ci.yml            # GitLab CI: SAST + Secret Detection
├── mongo-entrypoint.sh       # Crea el replica set rs0 de MongoDB
├── mongo-healthcheck.sh      # Healthcheck de MongoDB
├── secrets/                  # Contraseñas dev y keyfile (docker secrets)
├── frontend/                 # SPA única de Veridec (tickets en /, decisiones en /decisiones/*) + Dockerfile y nginx.conf (gateway nginx)
└── microservices/
    ├── common/               # DTOs y enums compartidos (EventType, EstadoTicket, KafkaResponseDto)
    ├── tickets-service/      # CRUD de tickets + historial (REST)
    └── decisiones-service/   # Clasificación con Laya (GraphQL + REST)
```

---

## 📦 Servicios

| Servicio | Puerto | Persistencia | Interfaz | Rol |
| --- | --- | --- | --- | --- |
| `frontend` | `8088` | — | **Web** (nginx) | SPA Angular: tickets en `/` + decisiones en `/decisiones/` + gateway a ambos servicios |
| `tickets-service` | `8081` | PostgreSQL `tickets_bd` | **REST** | CRUD de tickets, historial, productor/consumidor de eventos |
| `decisiones-service` | `8082` | MongoDB `decision_db` | **GraphQL** (principal) + **REST** | Clasificación con Laya y persistencia de decisiones |
| `tickets_bd` | `5432` | — | TCP | Persistencia relacional |
| `decision_db` | `27017` | — | TCP | Persistencia de decisiones (replica set `rs0`) |
| `kafka` | `9092` | — | TCP | Comunicación asíncrona entre servicios |
| `laya` | `8765` | — | HTTP | Motor de decisiones (clasificación local) |

---

## 🔄 Flujo extremo a extremo

```mermaid
sequenceDiagram
    autonumber
    actor U as 👤 Usuario
    participant T as 🎫 tickets-service
    participant PG as 🐘 PostgreSQL
    participant K as 📨 Kafka
    participant D as 🧠 decisiones-service
    participant MG as 🍃 MongoDB
    participant L as 🤖 Laya

    U->>T: POST /api/tickets
    T->>PG: INSERT ticket (PENDIENTE)
    T->>PG: INSERT outbox_event (TICKET_CREADO)
    Note over T,PG: Patrón Transactional Outbox
    T->>K: Publica TICKET_CREADO
    Note over K: topic tickets.events
    K->>D: Consume TICKET_CREADO
    D->>L: Clasificar ticket
    L-->>D: categoría · urgencia · probabilidad
    D->>MG: Guarda Decision
    D->>K: Publica TICKET_CLASIFICADO
    Note over K: topic decision.events
    K->>T: Consume TICKET_CLASIFICADO
    T->>PG: UPDATE ticket (PROCESADO)<br/>+ INSERT ticket_historial
    T-->>U: ✅ Ticket procesado
```

### 🚦 Estados y eventos

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE: POST /api/tickets
    PENDIENTE --> PROCESADO: TICKET_CLASIFICADO
    PENDIENTE --> ERROR: fallo en cualquier etapa
    PROCESADO --> ELIMINADO: DELETE (baja lógica)
    PENDIENTE --> ELIMINADO: DELETE (baja lógica)
    ERROR --> ELIMINADO: DELETE (baja lógica)
    PROCESADO --> [*]
    ERROR --> [*]
    ELIMINADO --> [*]
```

- **`EstadoTicket`**: `PENDIENTE`, `PROCESADO`, `ERROR`, `ELIMINADO` — los estados finales son `PROCESADO`, `ERROR` y `ELIMINADO`.
- **`EventType`**: `TICKET_CREADO`, `TICKET_CLASIFICADO`, `TICKET_PROCESADO`, `TICKET_ERROR`, `TICKET_ACTUALIZADO_MANUAL`, `TICKET_CORREGIDO`.

---

## 🚀 Puesta en marcha

### Requisitos

- ![Docker](https://img.shields.io/badge/-Docker_+_Compose_v2-2496ED?style=flat-square&logo=docker&logoColor=white)
- `curl` (opcional, para probar la API)

> Todo corre en contenedores: **no hace falta** tener Java/Maven instalado para levantar el proyecto.
> Para compilar en local: **Java 25** + **Maven 3.9+** o el wrapper `./mvnw` dentro de `microservices/`.

### 1. Secrets de desarrollo

El compose monta los secrets de `./secrets/`:

| Fichero | Para qué sirve |
| --- | --- |
| `db_tickets_password.txt` | Contraseña de PostgreSQL |
| `db_decision_password.txt` | Contraseña de MongoDB |
| `mongo-keyfile` | Keyfile para habilitar auth en el replica set |

### 2. Levantar todo

```bash
docker compose up -d --build
docker compose ps        # esperar a que todos los servicios queden healthy
```

### 3. Verificar los servicios

| Recurso | URL |
| --- | --- |
| 📘 Swagger UI (tickets) | <http://localhost:8081/swagger-ui.html> |
| 📄 OpenAPI JSON (tickets) | <http://localhost:8081/api-docs> |
| 🎮 GraphiQL (decisiones) | <http://localhost:8082/graphiql> |
| 📘 Swagger UI (decisiones) | <http://localhost:8082/docs> |
| 📄 OpenAPI JSON (decisiones) | <http://localhost:8082/v3/api-docs> |
| ❤️ Health de Laya | <http://localhost:8765/readyz> |
| 🎫 Frontend tickets | <http://localhost:8088/> |
| 🧠 Frontend decisiones | <http://localhost:8088/decisiones/> |

### 4. Prueba de humo

```bash
# 1) Crear un ticket (estado PENDIENTE; Laya lo clasificará en segundos)
curl -s -X POST http://localhost:8081/api/tickets \
  -H 'Content-Type: application/json' \
  -d '{"titulo":"No puedo resetear mi contraseña","descripcion":"He intentado 3 veces y no llega el email","urgencia":3}'
```

Esperar ~30 s (dos saltos de Kafka) y consultar:

```bash
# 2) El ticket debería tener estado PROCESADO + categoría, urgencia y probabilidad
curl -s http://localhost:8081/api/tickets/1
```

---

## 📡 API de `tickets-service` (REST)

> Base URL: `http://localhost:8081` · Documentación interactiva en [Swagger UI](http://localhost:8081/swagger-ui.html)

| Método | Ruta | Descripción | Respuestas |
| --- | --- | --- | --- |
| `GET` | `/api/tickets` | Lista todos los tickets | `200` |
| `GET` | `/api/tickets/{id}` | Detalle de un ticket | `200` / `404` |
| `POST` | `/api/tickets` | Crea un ticket | `201` + `Location` |
| `PUT` | `/api/tickets/{id}` | Actualización total (cambio manual) | `200` / `400` / `404` |
| `DELETE` | `/api/tickets/{id}?usuario={usuario}` | Baja lógica (`ELIMINADO`) | `204` / `400` / `404` |
| `GET` | `/api/tickets/{ticketId}/historial` | Historial completo de cambios | `200` / `404` |
| `GET` | `/api/tickets/{ticketId}/historial/ultimo` | Último cambio registrado | `200` / `404` |

> Cada cambio de estado, categoría o urgencia queda registrado en `ticket_historial` con su origen: **`SISTEMA`** (clasificación por Laya) o **`MANUAL`** (operador).

### Crear ticket — `TicketRequestDto`

```bash
curl -X POST http://localhost:8081/api/tickets \
  -H 'Content-Type: application/json' \
  -d '{
    "titulo": "No puedo resetear mi contraseña",
    "descripcion": "He intentado 3 veces y no llega el email de recuperación",
    "urgencia": 3
  }'
```

| Campo | Tipo | Restricciones |
| --- | --- | --- |
| `titulo` | string | obligatorio, máx. **200** caracteres |
| `descripcion` | string | obligatorio, máx. **4000** caracteres |
| `urgencia` | integer | entre **1** y **5** |

### Respuesta — `TicketResponseDto`

```json
{
  "id": 1,
  "codigo": "TCK-2025-000001",
  "titulo": "No puedo resetear mi contraseña",
  "descripcion": "He intentado 3 veces y no llega el email de recuperación",
  "categoria": "SOPORTE",
  "urgencia": 4,
  "probabilidad": 0.87,
  "estado": "PROCESADO",
  "decisionId": "9f2c…abcd",
  "fechaCreacion": "2025-11-08T10:15:30Z",
  "fechaActualizacion": "2025-11-08T10:16:02Z",
  "fechaProcesado": "2025-11-08T10:16:02Z",
  "version": 2
}
```

| Campo | Descripción |
| --- | --- |
| `id` | Identificador interno (autoincremento) |
| `codigo` | Código de negocio por secuencia: `TCK-<año>-<000000>` |
| `categoria` | Asignada por Laya (`SOPORTE`, `VENTAS`, `FACTURACION`, `INFORMATICA`) |
| `urgencia` | 1 (baja) – 5 (crítica); puede reasignarse por Laya |
| `probabilidad` | Confianza de la clasificación (0.0 – 1.0) |
| `estado` | `PENDIENTE` \| `PROCESADO` \| `ERROR` \| `ELIMINADO` |
| `decisionId` | `eventId` de la decisión en `decisiones-service` |
| `version` | Control de concurrencia (optimistic locking) |

### Historial — `HistorialResponseDto`

```json
{
  "id": 3,
  "estadoAnterior": "PENDIENTE",
  "estadoNuevo": "PROCESADO",
  "categoriaAnterior": null,
  "categoriaNueva": "SOPORTE",
  "urgenciaAnterior": 3,
  "urgenciaNueva": 4,
  "origen": "SISTEMA",
  "fechaCambio": "2025-11-08T10:16:02Z"
}
```

---

## 📡 API de `decisiones-service` (GraphQL + REST)

> Base URL: `http://localhost:8082`

### 🔷 GraphQL (interfaz principal)

- Endpoint: `POST /graphql`
- UI interactiva: [GraphiQL](http://localhost:8082/graphiql)

```graphql
# Queries
query {
  # Decisión por eventId
  decision(eventId: "9f2c…abcd") {
    codigo
    categoria
    urgencia
    probabilidad
    fechaDecision
  }

  # Últimas N decisiones (por defecto 20)
  decisiones(limit: 10) {
    ticketId
    categoria
    urgencia
    probabilidad
  }
}

# Mutaciones
mutation {
  # Análisis manual de un texto vía Laya
  analizar(ticketId: 1, texto: "El sistema se cae al facturar") {
    categoria
    urgencia
    probabilidad
  }
}
```

**Tipos del esquema**

- `Decision`: `id`, `eventType`, `codigo`, `ticketId`, `categoria`, `urgencia`, `probabilidad`, `fechaDecision`, `contexto`, `version`.
- Enums: `Categoria` (`SOPORTE`, `VENTAS`, `FACTURACION`, `INFORMATICA`), `Urgencia` (`NIVEL_1`…`NIVEL_5`), `Event` (valores de `EventType`, incluido `TICKET_CORREGIDO`) y `MotivoCorreccion` (motivos de corrección humana).
- Mutaciones: `analizar(ticketId, texto)` — clasifica un texto libre con Laya y registra la decisión.

### 🔶 REST (interfaz secundaria)

| Método | Ruta | Descripción |
| --- | --- | --- |
| `GET` | `/api/decisions?limit=50` | Lista decisiones (límite por defecto: 50) |
| `GET` | `/api/decisions/{eventId}` | Decisión por `eventId` |
| `POST` | `/api/decisions/analizar` | Analiza un texto con Laya |
| `DELETE` | `/api/decisions/{eventId}` | Elimina una decisión |
| `GET` | `/api/decisions/stats` | Estadísticas por categoría/urgencia |
| `POST` | `/api/decisions/{eventId}/feedback` | Validación humana de una decisión (corrección o confirmación) |

**Cuerpo de feedback — `DecisionFeedbackRequest`**

| Campo | Tipo | Restricciones |
| --- | --- | --- |
| `esCorrecta` | boolean | obligatorio |
| `categoriaCorrecta` | enum `Categoria` | obligatorio si la corrección (con `motivoCodigo`); ausente si se confirma |
| `urgenciaCorrecta` | enum `Urgencia` | opcional |
| `motivoCodigo` | enum `MotivoCorreccion` | obligatorio si es una corrección (`NO_ES_MI_DEPARTAMENTO`, `FALTA_INFORMACION`, `DUPLICADO`, `MAL_CLASIFICADO_POR_TEXTO`, `URGENCIA_INCORRECTA`, `OTRO`) |
| `motivo` | string | obligatorio si `motivoCodigo = OTRO`; máx. 500 caracteres |
| `empleadoId` | string | obligatorio |

Una confirmación (`esCorrecta: true`) no debe llevar `motivo`, `motivoCodigo` ni correcciones.

```bash
curl -s 'http://localhost:8082/api/decisions?limit=5'

curl -s -X POST http://localhost:8082/api/decisions/analizar \
  -H 'Content-Type: application/json' \
  -d '{"ticketId": 1, "texto": "El sistema se cae al emitir la factura"}'
```

**Cuerpo de `analizar` — `AnalizarRequest`**

| Campo | Tipo | Restricciones |
| --- | --- | --- |
| `ticketId` | long | obligatorio |
| `texto` | string | obligatorio, entre **3** y **2000** caracteres |

---

## 🗄 Bases de datos e inicialización

### 🐘 PostgreSQL — `tickets-service`

- Base **`tickets_bd`**, usuario **`tapulira`** (contraseña en `secrets/db_tickets_password.txt`).
- El esquema **no** se genera automáticamente (`spring.jpa.hibernate.ddl-auto=none`): lo crea `microservices/tickets-service/src/main/resources/init.sql` ejecutado por `entrypoint.sh` **solo en el primer arranque** (`spring.sql.init.mode=never` evita re-ejecutarlo).
- Tablas:
  - `tickets` — ticket con código de negocio por secuencia `ticket_codigo_seq`.
  - `ticket_historial` — cambios de estado/categoría/urgencia con origen (`SISTEMA`/`MANUAL`).
  - `outbox_event` — colas de publicación (Transactional Outbox).
  - `processed_events` — idempotencia de eventos consumidos desde Kafka.
- Pool **HikariCP** gestionado por Spring (`spring.datasource.*`).

### 🍃 MongoDB — `decisiones-service`

- Base **`decision_db`**, usuario **`tapulira`** (contraseña en `secrets/db_decision_password.txt`; `authSource=admin` se refiere a la base de autenticación, no al usuario).
- Replica set **`rs0`** creado por `mongo-entrypoint.sh`; auth habilitada mediante `secrets/mongo-keyfile`.
- Colección `decisiones` con índice `idx_fecha_decision` (`mongo-init.js`) + índices por `ticketId` y `codigo` vía Spring Data.

---

## 🔐 Configuración y secretos

| Variable | Valor (docker) | Consumo |
| --- | --- | --- |
| `SPRING_DATASOURCE_PASSWORD` | `secrets/db_tickets_password.txt` | `tickets-service` |
| `SPRING_DATA_MONGODB_PASSWORD` | `secrets/db_decision_password.txt` | `decisiones-service` |
| `SPRING_DATA_MONGODB_URI` | `mongodb://localhost:27017/decision_db` | `decisiones-service` |
| `KAFKA_BOOTSTRAP_SERVERS` | `kafka:9092` | ambos servicios |
| `LAYA_BASE_URL` | `http://laya:8765` | `decisiones-service` |
| `LAYA_MODE` | `client` | `decisiones-service` |

**Detalles de integración**

- **Kafka**: acks manuales (`ack-mode=manual_immediate`), tolerancia a errores de deserialización (`ErrorHandlingDeserializer`) y *dead-letter*.
- **Outbox**: `OUTBOX_PUBLISHER_DELAY_MS` = `2000` ms (`tickets-service`) / `1000` ms (`decisiones-service`).
- **Topics** (`tickets.events`, `decision.events`): 3 particiones y retención de 24 h, autogestionados por el broker KRaft.

---

## 🖥 Frontend

Una SPA **Angular 22** (**Veridec**) servida por un único contenedor **nginx** (`frontend`, puerto **8088**) que actúa como gateway del mismo origen, con lazy-loading por ruta para las dos secciones:

| Sección | URLs públicas | Servicio | Alcance |
| --- | --- | --- | --- |
| **Tickets** (`/`) | `/`, `/lista`, `/nuevo`, `/:id/detalle`, `/historial`, `/:id/historial`, `/:id/editar`, `/acceso` | `tickets-service` (REST) | CRUD de tickets, historial, métricas y formulario de alta/edición |
| **Decisiones** (`/decisiones/*`) | `/decisiones`, `/decisiones/lista`, `/decisiones/analizar`, `/decisiones/:id/detalle`, `/decisiones/acceso` | `decisiones-service` (GraphQL + REST) | Listado, detalle, estadísticas, análisis manual y feedback de correcciones |

- Un solo `frontend/Dockerfile` compila la SPA unificada (multi-stage, `node:22-alpine` → `nginx:alpine`).
- `frontend/nginx.conf` proxya `/api/tickets*` → `tickets-service:8081`, `/api/decisions*` y `/graphql` → `decisiones-service:8082`, con fallback SPA y caché larga de assets (gateway mismo origen, puerto **8088**).
- En desarrollo, un solo `cd frontend && npm ci && npm start` (puerto **4200**) sirve ambas secciones; el `proxy.conf.json` unificado apunta `/api/tickets` → `127.0.0.1:8081` y `/api/decisions` + `/graphql` → `127.0.0.1:8082`.
- La configuración base está en `frontend/src/app/shared/config/settings.ts`; solo la sección de decisiones permite alternar entre **API REST** y **GraphQL + REST** (mode switcher, por defecto GraphQL).

---

## 🧪 Tests y calidad

- **Backend** (`microservices/`): **JUnit 5** + **Testcontainers** (`2.0.5`) para pruebas de integración contra PostgreSQL/MongoDB reales (contenedores efímeros). Ejecutar con `./mvnw test` desde `microservices/` (o `./mvnw verify`).
- **Frontend** (`frontend/`): **Vitest** + **jsdom**; cubre casos de uso, mappers, HTTP simulado, formularios y renderizado de vistas. Un solo `npm test` desde `frontend/` ejecuta los tests de ambas secciones. Ejecutar con `npm test` (o `npm run build` para verificación de compilación).
- La SPA única se construye en multi-stage Docker sin toolchain de Node en producción.

---

## 🔁 CI/CD (GitLab)

`.gitlab-ci.yml` define los stages de calidad con plantillas de seguridad de GitLab:

| Stage | Tarea | Configuración |
| --- | --- | --- |
| `test` | **SAST** | `Security/SAST.gitlab-ci.yml` |
| `secret-detection` | **Secret Detection** | `Security/Secret-Detection.gitlab-ci.yml` · `SECRET_DETECTION_ENABLED=true` |

Los artefactos (SAST, detección de secretos) se reportan por merge request. No hay pipeline de despliegue todavía: el despliegue se hace manualmente con `docker compose up -d --build`.

---

## 🛠 Compilación local (desarrollo)

```bash
# Microservicios (Java 25 + Maven wrapper)
cd microservices
./mvnw clean verify

# Frontend unificado (Node 22 y npm 10)
cd frontend && npm ci && npm start
```

> Para levantar todo el stack basta con Docker; los comandos de compilación local son solo para desarrollo.
