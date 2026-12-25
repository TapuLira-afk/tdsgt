# TDSGT — Trazabilidad de decisiones en un sistema de gestión de tickets

Plataforma de microservicios que clasifica y prioriza tickets de soporte de forma automática con un motor de decisiones local, y registra la vida completa de cada ticket —eventos, decisiones e historial de cambios— como una traza auditable y consultable.

## Avisos

- No hay demo pública: todo el stack se levanta en local con Docker Compose.
- Los secretos de desarrollo (contraseñas de BD y keyfile de MongoDB) están en `secrets/`; son solo para entorno local.

## Reto y rol

El reto principal fue diseñar un flujo asíncrono fiable entre dos microservicios con dos bases de datos distintas (PostgreSQL y MongoDB): patrón Transactional Outbox para no perder eventos, consumo idempotente, dead-letter para errores de deserialización y una traza de auditoría completa con origen de cada cambio (`SISTEMA` o `MANUAL`).

Rol: desarrollo full-stack del proyecto de principio a fin —arquitectura de microservicios, ambos servicios, la SPA unificada, tests de integración y pipeline de calidad.

## Stack

- **Frontend:** Angular 22 (SPA única "Veridec" con lazy-loading por ruta), nginx como gateway mismo origen, Vitest + jsdom.
- **Backend:** Java 25, Spring Boot 4.1.1, Spring Cloud 2025.1.3, MapStruct, Lombok.
- **Datos y mensajería:** PostgreSQL 16 (tickets), MongoDB 8.3 en replica set `rs0` (decisiones), Apache Kafka 4.2.2 en modo KRaft.
- **Motor de decisiones:** Laya (`bmw8080/laya-decision-api`), motor de IA local que clasifica categoría, urgencia y probabilidad.
- **Infra:** Docker + Docker Compose, GitLab CI (SAST + Secret Detection).
- **Testing:** JUnit 5 + Testcontainers 2.0.5 (integración contra BDs reales), Vitest (frontend).

## Arquitectura

Dos microservicios comunicados de forma asíncrona por Kafka, cada uno con su propia base de datos, y un motor de decisiones local:

```mermaid
flowchart TB
    subgraph MS["Microservicios"]
        T["tickets-service — REST :8081"]
        D["decisiones-service — GraphQL + REST :8082"]
    end

    subgraph PERS["Persistencia"]
        PG[("PostgreSQL — tickets_bd :5432")]
        MG[("MongoDB — decision_db :27017 — rs0")]
    end

    subgraph INFRA["Motor e infraestructura"]
        K{{"Kafka KRaft :9092"}}
        L["Laya — motor IA local :8765"]
    end

    T -->|JPA| PG
    D -->|Spring Data| MG
    T ==>|produce/consume tickets.events| K
    D ==>|consume/produce decision.events| K
    D -->|HTTP| L
```

Flujo extremo a extremo: el usuario crea un ticket → `tickets-service` lo guarda en PostgreSQL con el patrón **Transactional Outbox** y publica `TICKET_CREADO` en Kafka → `decisiones-service` lo consume, llama a Laya para clasificarlo (categoría, urgencia, probabilidad), guarda la decisión en MongoDB y publica `TICKET_CLASIFICADO` → `tickets-service` consume ese evento, marca el ticket como `PROCESADO` y registra el cambio en su historial.

Estados del ticket: `PENDIENTE → PROCESADO` (o `ERROR` si falla alguna etapa, y `ELIMINADO` por baja lógica).

## Servicios

| Servicio | Puerto | Persistencia | Interfaz | Rol |
| --- | --- | --- | --- | --- |
| `frontend` | 8088 | — | Web (nginx) | SPA Angular: tickets en `/` + decisiones en `/decisiones/` + gateway a ambos servicios |
| `tickets-service` | 8081 | PostgreSQL `tickets_bd` | REST | CRUD de tickets, historial, productor/consumidor de eventos |
| `decisiones-service` | 8082 | MongoDB `decision_db` | GraphQL (principal) + REST | Clasificación con Laya y persistencia de decisiones |
| `kafka` | 9092 | — | TCP | Comunicación asíncrona entre servicios (topics `tickets.events` y `decision.events`) |
| `laya` | 8765 | — | HTTP | Motor de decisiones (clasificación local) |

## Endpoints

**`tickets-service` (REST, base `http://localhost:8081`):**

| Método | Ruta | Descripción |
| --- | --- | --- |
| `GET` | `/api/tickets` | Lista todos los tickets |
| `GET` | `/api/tickets/{id}` | Detalle de un ticket |
| `POST` | `/api/tickets` | Crea un ticket (estado `PENDIENTE`) |
| `PUT` | `/api/tickets/{id}` | Actualización total (cambio manual) |
| `DELETE` | `/api/tickets/{id}` | Baja lógica (`ELIMINADO`) |
| `GET` | `/api/tickets/{ticketId}/historial` | Historial completo de cambios con origen (`SISTEMA`/`MANUAL`) |
| `GET` | `/api/tickets/{ticketId}/historial/ultimo` | Último cambio registrado |

**`decisiones-service` (GraphQL en `POST /graphql` + REST secundario, base `http://localhost:8082`):**

| Método | Ruta | Descripción |
| --- | --- | --- |
| `GET` | `/api/decisions?limit=50` | Lista decisiones |
| `GET` | `/api/decisions/{eventId}` | Decisión por `eventId` |
| `POST` | `/api/decisions/analizar` | Analiza un texto libre con Laya |
| `GET` | `/api/decisions/stats` | Estadísticas por categoría/urgencia |
| `POST` | `/api/decisions/{eventId}/feedback` | Validación humana de una decisión (corrección o confirmación) |

Documentación interactiva: Swagger UI (`/swagger-ui.html` en tickets, `/docs` en decisiones) y GraphiQL (`/graphiql`).

## Despliegue

Despliegue manual con `docker compose up -d --build`: un solo comando levanta los 7 servicios (2 microservicios, 2 bases de datos, Kafka, Laya y el frontend con nginx como gateway). No hay pipeline de despliegue; el CI de GitLab se centra en calidad (SAST + Secret Detection por merge request).

## Resultados

- Traza auditable completa: cada cambio de estado, categoría o urgencia queda registrado con su origen (sistema u operador).
- Flujo asíncrono fiable: Transactional Outbox + consumo idempotente (`processed_events`) + dead-letter ante errores de deserialización.
- Tests de integración contra bases de datos reales con Testcontainers (nada de BDs simuladas).
- Dos interfaces de API para el mismo dominio (REST y GraphQL) documentadas con OpenAPI.
- SPA unificada servida por un único contenedor nginx que actúa de gateway mismo origen, sin CORS.

## Limitaciones y siguientes pasos

- Sin despliegue público ni pipeline de CD: el proyecto se ejecuta en local o en un entorno con Docker.
- El motor de decisiones es un modelo local básico (Laya); una siguiente pasada podría incorporar reentrenamiento con el feedback humano ya registrado (`/feedback`).
- La autenticación del frontend es una puerta simulada; no hay gestión real de usuarios ni permisos.
- Faltaría observabilidad (métricas y trazas distribuidas) para explorar el comportamiento del flujo asíncrono en producción.
