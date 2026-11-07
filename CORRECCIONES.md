# Informe de correcciones y cambios

Este documento recoge **qué estaba roto**, **por qué** y **cómo se ha corregido** en el proyecto
`tdsgt` (trazabilidad de decisiones para un sistema de tickets), además del **frontend** añadido,
los **tests** y la **validación end-to-end** realizada.

Fecha: 2026-11-07 · Estado: compila, arranca y funciona de punta a punta.

---

## 1. Resumen ejecutivo

| Área | Antes | Ahora |
|------|-------|-------|
| Compilación | `decisiones-service` no compilaba (clase duplicada, API *preview*, getters inexistentes) | Los 5 módulos compilan con Java 25 |
| Arranque | Mongo apuntaba a `localhost`, UUID sin codec, scheduling desactivado, healthchecks rotos | Stack completo `docker compose up -d` sano |
| GraphQL | Esquema sin `type Query`/`Mutation` → schema inválido | `decision`, `decisiones` y `analizar` operativos |
| Kafka | Contrato roto (topics, doble codificación JSON, consumer que solo logueaba) | Flujo `tickets.events` → decisión → `decision.events` → clasificación aplicada |
| Integración Laya | Endpoint y DTOs inventados (`/v1/decisions`, `answers` como lista) | Cliente real `/v1/decide` con `answers` como mapa |
| API REST tickets | Sin validaciones, `PUT` incompleto, `DELETE` con body, handler de validación mal importado | Validación Jakarta, `PUT` mapeado, `DELETE ?usuario=`, errores 400 con detalle |
| Frontend | No existía | SPA en `frontend/` servida por nginx (puerto 8088) con proxy a ambos servicios |
| Tests | Solo `contextLoads` (requerían infraestructura) | **51 tests** unitarios/de slice, todos en verde |

---

## 2. Arquitectura resultante

```
Navegador ──▶ frontend (nginx :8088)
                 ├─ /api/tickets/**   ──▶ tickets-service   :8081  (Spring MVC + JPA + Postgres)
                 ├─ /api/decisions/** ──▶ decisiones-service:8082  (WebFlux + Mongo + GraphQL)
                 └─ /graphql          ──▶ decisiones-service:8082

tickets-service ──(tickets.events)──▶ decisiones-service
decisiones-service ──(decision.events)──▶ tickets-service
Outbox (tabla Postgres / colección Mongo) + @Scheduled → publicación fiable en Kafka
```

- **Hexagonal**: dominio (`domain/model`, `domain/valueobject`) sin dependencias de framework;
  puertos en `application/usecases`; adaptadores en `infrastructure`/`infraestructure`.
- **Outbox pattern**: el evento se persiste en la misma transacción que el cambio de estado y un
  publicador programado lo envía a Kafka (reintentos y estado `PENDING/PUBLISHED/FAILED`).
- **Idempotencia**: `processed_events` (tickets) y `existsById(eventId)` (decisiones).

---

## 3. Fallos encontrados y correcciones

### 3.1 `decisiones-service` no compilaba

| Fallo | Detalle | Corrección |
|-------|---------|------------|
| Clase duplicada | `application/service/kafka/DecisionConsumerImpl.java` contenía `public class DecisionServiceImpl implements DecisionService` (interfaz inexistente) y existía otro `DecisionServiceImpl.java` | Eliminado el duplicado; `DecisionConsumerImpl` reescrito como consumidor real y `DecisionServiceImpl` reubicado en `application/service/` |
| API *preview* | `import java.util.concurrent.StructuredTaskScope.TimeoutException` (preview deshabilitada en Java 25) | `java.util.concurrent.TimeoutException` |
| Getters inexistentes | `DecisionProducerImpl`/`OutboxPublisher` usaban `getPayload()`, `getTopic()`, `getEventType()`… que no existían en `OutboxEvent` | `OutboxEvent` reconstruido con `id, aggregateId, topic, eventType, payload, status, createdAt, processedAt, retryCount, lastError` |
| Repositorios inválidos | `OutboxRepository` declaraba `@Query` de actualización (no soportado en repos reactivos) y `deleteByStatus…` inexistentes | Actualizaciones vía `ReactiveMongoTemplate` en `OutboxUpdateRepository`; `OutboxCleaner` usa `mongoTemplate.remove(...)` |
| `Pageable` erróneo | `DecisionRepository` importaba `org.springdoc.core.converters.models.Pageable` | `org.springframework.data.domain.Pageable` |
| Dominio contaminado | `DecisionDocument` usaba las clases generadas por GraphQL Codegen (`CategoriaTO`, `EventTO`, `UrgenciaTO`) | Dominio con `CategoriaTicket`, `UrgenciaTicket` y `EventType`; las clases `*TO` quedan solo en el adaptador/mapper |
| Transacciones | `TransactionalOperator` sin `ReactiveMongoTransactionManager` (no habría arrancado) | Eliminado |
| Scheduling | `@Scheduled` de outbox/cleaner sin `@EnableScheduling` | Añadido en `ServiceApplication` |
| Serialización | `KafkaSender<String,Object>` con `JsonSerializer` enviando un `String` → doble codificación | `KafkaSender<String,String>` y payload ya serializado con `ObjectMapper` |

### 3.2 GraphQL

- El esquema **no declaraba `type Query` ni `type Mutation`**: GraphQL no arrancaba.
  Añadidos `decision(eventId)`, `decisiones(limit)` y `analizar(ticketId, texto)`.
- `DecisionGraphQlController` estaba en un directorio suelto (`infrastructure/controller/`) con un
  `package` distinto al de su ruta y llamaba a setters sobre tipos generados. Reubicado en
  `infrastructure/adapter/controller/` y adaptado al dominio.
- Se añadió `DecisionRestController` (`/api/decisions`) como API de apoyo para el frontend:
  listado, detalle, `POST /analizar`, `DELETE` y `/stats`.
- `GraphQlScalarConfig` registra `Long` y `DateTime`; `spring.graphql.graphiql.enabled=true`
  (disponible en `/graphiql`).

### 3.3 MongoDB (Spring Boot 4)

- **Las propiedades cambiaron de prefijo**: en Boot 4.1 la conexión se configura con
  `spring.mongodb.*`; `spring.data.mongodb.uri` quedó como alias deprecado que **no aplicaba el
  `uri`**, por lo que el cliente intentaba `localhost:27017` sin credenciales
  (`credential=null`). Corregido en `application.properties`.
- **UUID**: faltaba `spring.mongodb.representation.uuid=standard`; sin ello
  `CodecConfigurationException: The uuidRepresentation has not been specified`.
- **Índice único de `ticketId`**: un ticket puede recibir varias decisiones; en `mongo-init.js`
  `idx_ticket_id_unique` pasa a índice no único.
- `@Indexed(unique=true)` retirado de `DecisionDocument` por el mismo motivo.
- `mongo-init.js` insertaba un documento de ejemplo con el **esquema antiguo** (`_id` ObjectId,
  `urgencia` numérica, sin `eventType`/`codigo`): al deserializar, `/api/decisions` y GraphQL
  fallaban con `ConverterNotFoundException: ObjectId → UUID`. Se eliminó el dato semilla.
- `mongo-init.js` creaba `{ticketId:1}` con nombre `idx_ticket_id` mientras
  `auto-index-creation` creaba otro índice para el mismo campo con nombre `ticketId` →
  `IndexOptionsConflict` al arrancar. El script ya no crea los índices de `@Indexed`
  (`ticketId`, `codigo`); deja solo `idx_fecha_decision` y `idx_categoria_urgencia`.

### 3.4 Integración con Laya (IA local)

El cliente estaba escrito contra una API que no existe. La API real (OpenAPI en
`http://laya:8765/openapi.json`) es:

```
POST /v1/decide
{ "api_version": "1", "request_id": "ticket-3", "state": { "subject": "...", "body": "..." }, "questions": { ... } }
```

y `answers` es un **objeto** `{ "categoria": { "choice": "FACTURACION", ... }, "urgencia": { "score": 0.02, ... } }`.

Correcciones:

- `LayaAnswerDto` → `(type, choice, Double score, Map<String,Double> probabilities, Double confidence)`.
- `LayaApiResponse` → `(apiVersion, requestId, Map<String,LayaAnswerDto> answers)` con `porNombre()`.
- Eliminado `LayaProbabilityDto` (ya no aplica).
- `LayaDecisionServiceImpl` llama a `/v1/decide` con `state` y `api_version`, y `score` se usa tal
  cual (ya viene en escala 0–4): `UrgenciaTicket.desdeScoreLaya(score)`.
- Fallback intacto: si Laya falla o el texto está vacío se devuelve `SOPORTE / NIVEL_3 / 0.0`.

### 3.5 Contrato Kafka

- Topics definitivos: **`tickets.events`** (tickets → decisiones) y **`decision.events`**
  (decisiones → tickets). Antes había tres nombres distintos (`tickets.events`,
  `ticket.creado`, `tickets.decisions`) y consumidores cruzados.
- El consumidor de decisiones filtra `TICKET_CREADO`; el de tickets aplica
  `TICKET_CLASIFICADO` sobre el ticket (`TicketService.aplicarDecision`).
- Se eliminó la doble codificación: los productores serializan con `ObjectMapper` y envían `String`.
- `TicketConsumerServiceImpl` ya no solo loguea: persiste la clasificación, el historial y el estado.
- `KafkaConfig` de tickets eliminado: declaraba
  `ConcurrentKafkaListenerContainerFactory<String,Object>` con `ConsumerFactory<String,Object>`, que
  no encaja con el `ConsumerFactory<Object,Object>` de Boot. Se usa el factory por defecto con
  `spring.kafka.listener.ack-mode=manual`.

### 3.6 `tickets-service` (REST, validación y errores)

| Fallo | Corrección |
|-------|------------|
| `TicketRequestDto` sin validaciones | `@NotBlank/@Size(max=200)` título, `@NotBlank/@Size(max=4000)` descripción, `@Min(1)/@Max(5)` urgencia |
| `PUT /api/tickets/{id}` reconstruía el ticket e ignoraba campos | `@Valid` + `TicketRestMapper.toDtoTicket` + `setId(id)` |
| `DELETE /api/tickets/{id}` recibía `@RequestBody String user` | `@RequestParam(name="usuario", defaultValue="sistema")` |
| `GlobalExceptionHandler` importaba `org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException` (nunca se lanzaba) | `org.springframework.web.bind.MethodArgumentNotValidException`; 400 con `details` por campo |
| `HistorialServiceImpl.registrarClasificacion` insertaba `estado_nuevo` nulo → violación NOT NULL | `.estadoNuevo(ticket.getEstado())` |
| Categoría en minúsculas rompía la UI | Se normaliza a nombre de enum (`SOPORTE`, …) al aplicar la decisión y en el payload de decisiones |
| Sin CORS para el frontend | `infraestructure/config/CorsConfig.java` (WebMvcConfigurer) |
| `ServiceApplication` excluía `SimpleDiscoveryClient` | Eliminado; se registra en Eureka |
| UUID/serialización Jackson en `Instant` | `ddl-auto=none`, `open-in-view=false`, `jdbc.time_zone=UTC` y `jackson-datatype-jsr310` |

### 3.7 Configuración y arranque

- `mvn` fallaba con `Could not open file channel for NamedLockKey ...` porque `~/.m2` era de solo
  lectura en el entorno: se compila con
  `-Daether.syncContext.named.factory=noop -Dmaven.repo.local=/home/lira/.m2/repository`.
- **JDK 23+ desactiva los procesadores de anotaciones implícitos**: `common` no declaraba
  `annotationProcessorPaths` y Lombok no generaba `KafkaResponseDto.builder()` al recompilar.
  Añadido `maven-compiler-plugin` con `annotationProcessorPaths` (Lombok) en `microservices/common/pom.xml`.
- `entrypoint.sh` de decisiones exportaba `SPRING_MONGODB_URI` (propiedad obsoleta) →
  `SPRING_DATA_MONGODB_URI`.
- `docker-compose.yml`: `LAYA_BASEURL` → `LAYA_BASE_URL`, `EUREKA_DEFAULT_ZONE` explícito,
  healthcheck de decisiones sin `curl` (no existe en la imagen JRE), volumen Postgres condicionado
  a `service_healthy`.

---

## 4. Infraestructura Docker

- `mongo-healthcheck.sh` (nuevo): el healthcheck anterior ejecutaba `rs.initiate` sin autenticar y
  fallaba con `Command replSetInitiate requires authentication`. El script autentica con las
  credenciales del secreto, inicia el replica set `rs0` una sola vez y espera a ser primario.
- Volumen Postgres vacío: `init.sql` no se ejecutaba porque `PGDATA` ya existía; se recreó el
  volumen (`docker volume rm tdsgt_pgdata`) y ahora el esquema se crea al arrancar.
- `buildx` fallaba por escritura en `~/.docker/buildx` (FS de solo lectura): se usa
  `DOCKER_CONFIG`/`BUILDX_CONFIG` bajo `.build/` del repo.
- Añadido `.dockerignore` (`.git`, `.build`, `**/target`, `frontend`, `secrets`, …) para imágenes
  pequeñas y builds reproducibles.
- Servicio `frontend` (nginx:alpine) en `docker-compose.yml`, publicando `8088:80`.

---

## 5. Frontend añadido (`frontend/`)

SPA estática, sin dependencias ni CDN, con diseño tipo «expediente técnico»:

- `index.html` — estructura semántica en español, contadores, panel de decisiones.
- `styles.css` — sistema de diseño con variables, tema claro/oscuro y responsive.
- `app.js` — lógica vanilla: CRUD de tickets, historial, clasificación manual, polling cada 5 s
  (persistido en `localStorage`), modales con *focus trap*, toasts `aria-live` y escape XSS de
  todos los datos del servidor.
- `nginx.conf` — estáticos + reverse proxy a `tickets-service:8081`, `decisiones-service:8082`
  (`/api/tickets`, `/api/decisions`, `/graphql`) con `resolver 127.0.0.11` para tolerar cambios de
  IP de los contenedores, CSP y cabeceras de seguridad.
- `README.md` — guía de despliegue y pruebas manuales.

![Vista del frontend](browser-screenshots/frontend-final.png)

---

## 6. Tests

Se sustituyeron los `contextLoads` (que exigían Postgres/Mongo/Kafka) por pruebas aisladas:

| Módulo | Fichero | Tests |
|--------|---------|-------|
| tickets | `application/services/TicketServiceImplTest` | 5 (alta, actualización, 404, borrado idempotente, clasificación) |
| tickets | `infraestructure/controller/TicketControllerTest` (`@WebMvcTest`) | 7 (validación 400, 201 + `Location`, 404, PUT, DELETE con/sin `usuario`) |
| tickets | `application/services/kafka/TicketConsumerServiceImplTest` | 4 (aplica decisión, duplicado, ignora `TICKET_CREADO`, 404) |
| tickets | `infraestructure/adapters/mapper/TicketRestMapperTest` | 2 |
| decisiones | `application/service/DecisionServiceImplTest` | 6 (enriquecido, outbox, idempotencia, errores) |
| decisiones | `application/service/LayaDecisionServiceImplTest` | 3 (fallback vacío, Laya caída, preguntas) |
| decisiones | `infrastructure/adapter/mapper/DecisionMapperTest` | 4 |
| decisiones | `infrastructure/adapter/dto/LayaApiResponseTest` | 2 (contrato real de Laya) |
| decisiones | `domain/valueobject/CategoriaTicketTest` | 7 |
| decisiones | `domain/valueobject/UrgenciaTicketTest` | 10 |
| eureka | `ServerApplicationTests` | 1 (`contextLoads`) |
| **Total** | | **51** |

Ejecución (requiere `clean` para evitar clases incrementales obsoletas):

```bash
cd microservices
./mvnw -o clean test -Daether.syncContext.named.factory=noop \
       -Dmaven.repo.local=/home/lira/.m2/repository
# tickets 18 · decisiones 32 · eureka 1 → BUILD SUCCESS
```

---

## 7. Validación end-to-end

Con el stack levantado (`docker compose up -d`):

1. `POST http://localhost:8088/api/tickets` con tres casos reales.
2. El outbox los publica en `tickets.events`; decisiones clasifica con Laya y publica en
   `decision.events`; tickets aplica categoría, urgencia, probabilidad, `decisionId` e historial.

Resultado observado:

```
1  PROCESADO  SOPORTE      3  0.6325   (VPN, error 619)
2  PROCESADO  VENTAS       3  0.4714   (cotización 40 licencias)
3  PROCESADO  FACTURACION  3  0.9825   (cobro duplicado)
```

- `GET /api/decisions/stats` → `{"porCategoria":{"SOPORTE":1,"VENTAS":1,"FACTURACION":1,"INFORMATICA":0},"total":3}`
- GraphQL: `{ decisiones(limit:3){ ticketId categoria urgencia probabilidad } }` devuelve las tres.
- `GET /api/tickets/1/historial` → alta `PENDIENTE` (CREACION) + clasificación (DECISION) con
  `PROCESADO` y `SOPORTE`.
- UI: tres tarjetas clasificadas, panel de decisiones con 1 · 33 % por categoría
  (`browser-screenshots/frontend-final.png`).

---

## 8. Cómo ejecutar

```bash
# 1) Compilar y testear
cd microservices
./mvnw -o clean test -Daether.syncContext.named.factory=noop \
       -Dmaven.repo.local=/home/lira/.m2/repository

# 2) Levantar todo (necesita el daemon de Docker accesible)
cd ..
export DOCKER_HOST=unix:///var/run/docker.sock
docker compose build
docker compose up -d

# 3) Abrir la aplicación
#    Frontend:  http://localhost:8088
#    GraphiQL:  http://localhost:8082/graphiql
#    Swagger:   http://localhost:8081/swagger-ui.html · http://localhost:8082/docs
#    Eureka:    http://localhost:8761
```

Servicios: `eureka-server` (8761), `tickets_bd` (Postgres 16), `decision_db` (Mongo 8.3, replica set),
`kafka` (KRaft), `laya` (8765), `tickets-service` (8081), `decisiones-service` (8082),
`frontend` (8088).

---

## 9. Notas y trabajo pendiente

- El directorio `target/` de `common` **está versionado** en git (el `.gitignore` original no lo
  excluye), por lo que cada build ensucia el árbol de trabajo. Recomendado añadir
  `microservices/**/target/` y `!**/target/.gitkeep` al `.gitignore` y `git rm -r --cached`.
- Las imágenes se construyen con `maven:3.9-eclipse-temurin-25`; la primera build descarga esa
  imagen y las dependencias (no están cacheadas en el host).
- `LayaQuestionFactory` mantiene las preguntas en español; si se cambia el modelo de Laya hay que
  revisar `criteria`/`legend` (el `score` debe seguir en escala 0–4).
- Los datos de demostración se pueden resetear con `TRUNCATE … RESTART IDENTITY CASCADE` en
  Postgres y `deleteMany({})` sobre `decisiones`/`outbox_events` en Mongo.
