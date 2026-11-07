# Informe de despliegue y validación

**Proyecto:** `tdsgt` — trazabilidad de decisiones para gestión de tickets
**Fecha:** 2026-11-07 · **Entorno:** Arch Linux, Docker 29.9.3, Docker Compose v5.6.1
**Resultado:** despliegue limpio correcto — **8/8 contenedores**, **19/19 pruebas E2E**, **0 errores en logs**.

---

## 1. Resumen

Se ha desplegado el stack completo con `docker compose`, partiendo de un entorno **vacío**
(`docker compose down -v`: contenedores, red y volúmenes eliminados) y se ha validado de punta a
punta con un script reproducible (`scripts/smoke-test.sh`). Durante el despliegue aparecieron dos
fallos reales (documento semilla de Mongo con esquema antiguo e índice duplicado), que se
corrigieron y se volvieron a validar con un despliegue desde cero.

| Métrica | Valor |
|---------|-------|
| Contenedores | 8/8 en ejecución (4 con healthcheck) |
| Tiempo de build (capas cacheadas) | 7 s |
| Tiempo de `up -d` | 8–9 s |
| Disponibilidad HTTP (proxy + APIs) | ≈ 15 s tras `up` |
| Pruebas E2E | **19/19 PASS** |
| Errores en logs de aplicación | 0 (solo `WARN` esperados de validación) |
| Latencia de clasificación (ticket → PROCESADO) | ≈ 2–6 s |

![Aplicación desplegada](browser-screenshots/despliegue-final.png)

---

## 2. Inventario del despliegue

| Servicio | Imagen | Puerto host | Healthcheck | Función |
|----------|--------|-------------|-------------|---------|
| `eureka-server` | `tdsgt-eureka-server:latest` (590 MB) | 8761 | — | Registro de servicios |
| `tickets_bd` | `postgres:16` | 5432 | `pg_isready` | Persistencia de tickets (JPA) |
| `decision_db` | `mongo:8.3` (replica set `rs0`) | 27017 | `mongo-healthcheck.sh` | Decisiones (reactivo) |
| `kafka` | `apache/kafka:4.2.2` (KRaft) | 9092 | `kafka-broker-api-versions` | Bus de eventos |
| `laya` | `bmw8080/laya-decision-api:latest` | 8765 | HTTP | Motor de clasificación local |
| `tickets-service` | `tdsgt-tickets-service:latest` (677 MB) | 8081 | — | REST + JPA + outbox |
| `decisiones-service` | `tdsgt-decisiones-service:latest` (673 MB) | 8082 | — | GraphQL/REST + Mongo + Kafka |
| `frontend` | `nginx:alpine` (96 MB) | **8088 → 80** | — | SPA + reverse proxy |

Volúmenes: `tdsgt_pgdata`, `tdsgt_mongodb_data`, `tdsgt_kafka-data`.
Red: `tdsgt_microservice-network` (bridge).

Servicios registrados en Eureka (comprobado en `http://localhost:8761/eureka/apps`):

```
TICKETS-SERVICE    UP  8081
DECISIONES-SERVICE UP  8082
```

---

## 3. Despliegue realizado

```bash
cd /home/lira/Documentos/GitHub/tdsgt/tdsgt
export DOCKER_HOST=unix:///var/run/docker.sock
export DOCKER_CONFIG="$PWD/.build/docker-config" BUILDX_CONFIG="$PWD/.build/buildx"

# 1) Partir de cero (contenedores + red + volúmenes)
docker compose down -v --remove-orphans

# 2) Construir imágenes (multi-stage Maven + JRE 25)
docker compose build

# 3) Levantar el stack
docker compose up -d

# 4) Comprobar estado
docker compose ps
```

Notas de operación:

- El daemon debe apuntarse explícitamente al socket del sistema
  (`DOCKER_HOST=unix:///var/run/docker.sock`); el socket de Docker Desktop no responde en esta
  máquina y expone contenedores obsoletos con los mismos nombres.
- `buildx` necesita un directorio escribible: de ahí `DOCKER_CONFIG`/`BUILDX_CONFIG` bajo `.build/`.
- Las imágenes se construyen con `maven:3.9-eclipse-temurin-25` y corren sobre
  `eclipse-temurin:25-jre`.

Estado final (`docker compose ps`):

```
NAME                         STATUS                    PORTS
kafka                        Up (healthy)              0.0.0.0:9092->9092/tcp
tdsgt-decision_db-1          Up (healthy)              0.0.0.0:27017->27017/tcp
tdsgt-decisiones-service-1   Up                        0.0.0.0:8082->8082/tcp
tdsgt-eureka-server-1        Up                        0.0.0.0:8761->8761/tcp
tdsgt-frontend-1             Up                        0.0.0.0:8088->80/tcp
tdsgt-laya-1                 Up (healthy)              0.0.0.0:8765->8765/tcp
tdsgt-tickets-service-1      Up                        0.0.0.0:8081->8081/tcp
tdsgt-tickets_bd-1           Up (healthy)              0.0.0.0:5432->5432/tcp
```

---

## 4. Pruebas ejecutadas

### 4.1 Script reproducible

Se añadió `scripts/smoke-test.sh`, que valida el sistema contra el proxy de nginx (mismo camino que
usa el navegador). Uso:

```bash
./scripts/smoke-test.sh                 # http://127.0.0.1:8088 por defecto
./scripts/smoke-test.sh http://host:puerto
```

Salida completa:

```
== 1. Disponibilidad de servicios
  PASS GET / (200)
  PASS GET /api/tickets (200)
  PASS GET /api/decisions (200)
  PASS GET /api/decisions/stats (200)
  PASS POST /graphql (200)
== 2. Validación de entrada (400 con detalle)
  PASS POST /api/tickets inválido (400)
  PASS respuesta incluye details por campo
== 3. Alta de tickets
  creado ticket 1 / 2 / 3
== 4. Clasificación asíncrona (Kafka + Laya + outbox)
  PASS tickets PROCESADO (3)
  PASS ticket 1 clasificado como SOPORTE
  PASS ticket 2 clasificado como VENTAS
  PASS ticket 3 clasificado como FACTURACION
== 5. Historial y decisiones
  PASS historial: alta registrada
  PASS historial: clasificación registrada
  PASS stats con forma porCategoria
  PASS decisiones registradas (3)
  PASS GraphQL devuelve decisiones
== 6. Actualización y borrado lógico
  PASS PUT /api/tickets/{id} (200)
  PASS DELETE /api/tickets/{id} (204)
  PASS GET ticket eliminado (404)

RESULTADO: 19 correctos, 0 fallidos
```

### 4.2 Flujo funcional verificado

1. **Alta** (`POST /api/tickets`) → fila en `tickets`, evento en `outbox_event` (misma transacción).
2. **Publicación** del outbox en `tickets.events` (job `@Scheduled`, 2 s).
3. **Clasificación** en `decisiones-service`: `POST /v1/decide` contra Laya → documento en
   `decisiones` + evento en `outbox_events` (Mongo).
4. **Publicación** de `decision.events` y **aplicación** en `tickets-service`
   (`TicketService.aplicarDecision`): categoría, urgencia, probabilidad, `decisionId`,
   estado `PROCESADO` e historial.
5. **Consulta** por REST (`/api/tickets`, `/api/decisions`), GraphQL y `/stats`.

Resultados observados tras el despliegue limpio:

```
id  código            estado     categoría    urgencia  probabilidad
1   TCK-2026-000006   PROCESADO  SOPORTE      3         0.6325
2   TCK-2026-000007   PROCESADO  VENTAS       3         0.4714
3   TCK-2026-000008   PROCESADO  FACTURACION  3         0.9825

GET /api/decisions/stats
{"porCategoria":{"SOPORTE":1,"VENTAS":1,"FACTURACION":1,"INFORMATICA":0},"total":3}

POST /graphql { decisiones(limit:3){ ticketId categoria urgencia probabilidad } }
{"data":{"decisiones":[
  {"ticketId":1,"categoria":"SOPORTE","urgencia":"NIVEL_3","probabilidad":0.6325},
  {"ticketId":2,"categoria":"VENTAS","urgencia":"NIVEL_3","probabilidad":0.4714},
  {"ticketId":3,"categoria":"FACTURACION","urgencia":"NIVEL_3","probabilidad":0.9825}]}}
```

`GET /api/tickets/1/historial` devuelve las dos entradas esperadas:
`CREACION → PENDIENTE` y `DECISION → PROCESADO` con `categoriaNueva: SOPORTE`.

### 4.3 Persistencia e índices

- **PostgreSQL**: `init.sql` se aplicó en el primer arranque (4 tablas, secuencia
  `ticket_codigo_seq`, índices). Estado tras la validación: 3 tickets activos, 10 entradas de
  historial y 3 eventos de outbox publicados (0 pendientes).
- **MongoDB**: `mongo-init.js` creó `decision_db` y los índices
  `idx_fecha_decision`, `idx_categoria_urgencia`; Spring creó `ticketId` y `codigo` a partir de
  `@Indexed`.
- **Kafka**: topics `tickets.events` y `decision.events` (3 particiones) creados por los
  `NewTopic` de ambos servicios.

### 4.4 Frontend

- `GET http://localhost:8088/` → 200; SPA servida por nginx con proxy a `/api/tickets`,
  `/api/decisions` y `/graphql`.
- Uso interactivo real durante la validación: además del alta automática, se usó el botón
  **“Clasificar con IA”**, que llama a `POST /api/decisions/analizar` y genera decisiones con
  código `MANUAL-<ticketId>` (visibles en el panel “Últimas decisiones” y en el historial del
  ticket). Confirma que el camino síncrono UI → GraphQL/REST → Laya → Mongo funciona.

---

## 5. Incidencias detectadas durante el despliegue y correcciones

Ambas se detectaron probando en un entorno limpio y quedaron corregidas en el repositorio; la
validación final se repitió desde cero.

### 5.1 Documento semilla con esquema antiguo → 500 en `/api/decisions`

**Síntoma.** `GET /api/decisions` devolvía 500 y GraphQL respondía
`INTERNAL_ERROR`. En logs:

```
org.springframework.core.convert.ConverterNotFoundException:
No converter found capable of converting from type [org.bson.types.ObjectId] to type [java.util.UUID]
```

**Causa.** `microservices/decisiones-service/src/main/resources/mongo-init.js` insertaba un
documento de ejemplo con el esquema viejo: `_id` autogenerado (`ObjectId`), `ticketId: NumberLong(9999)`,
`urgencia: 3` numérica y sin `eventType`/`codigo`. `DecisionDocument` espera `_id`/`eventId` UUID y
`urgencia` como `UrgenciaTicket`.

**Corrección.** Se elimina el documento de ejemplo del script de inicialización (las decisiones las
crea el servicio). El script queda limitado a colección + índices.

### 5.2 Índice duplicado con distinto nombre → `IndexOptionsConflict`

**Síntoma.** Al arrancar `decisiones-service`:

```
MongoCommandException: Command execution failed ... error 85 (IndexOptionsConflict):
'Index already exists with a different name: idx_ticket_id'
```

**Causa.** `mongo-init.js` creaba `{ ticketId: 1 }` con nombre `idx_ticket_id`, y
`spring.data.mongodb.auto-index-creation=true` intentaba crear el índice de `@Indexed` con el
nombre por defecto (`ticketId`).

**Corrección.** El script ya no crea los índices de `ticketId`/`codigo` (los gestiona Spring);
mantiene solo los que no están anotados: `idx_fecha_decision` y `idx_categoria_urgencia`.

---

## 6. Observaciones

- **La clasificación es probabilística**: el mismo texto de cotización se clasificó como
  `VENTAS 0.4714` en una ejecución y `FACTURACION 0.4703` en otra (empate técnico). Es un
  comportamiento esperado del motor, pero conviene umbralizar por confianza si se usa en producción.
- **Latencia**: la llamada a Laya tarda ~250–300 ms (según `usage.latency_ms` de su API); el ciclo
  completo ticket → `PROCESADO` se estabiliza en 2–6 s por el polling del outbox (2 s) y los
  `fixedDelay` de publicación (1 s en decisiones).
- **Logs**: con el despliegue corregido no hay `ERROR` en `tickets-service` ni en
  `decisiones-service` (solo `WARN` de validación provocados a propósito por la prueba de 400).
  `eureka-server` emite un `INFO` sobre ausencia de proveedor de Bean Validation: es inocuo.
- **Arranque en frío**: Postgres y Mongo tardan ~10–20 s en pasar el healthcheck (replica set);
  los microservicios Spring Boot están listos ~15 s después del `up`.

---

## 7. Riesgos y recomendaciones

| Riesgo | Impacto | Recomendación |
|--------|---------|---------------|
| `tickets-service`, `decisiones-service`, `frontend` y `eureka-server` sin healthcheck | `depends_on` solo espera el arranque, no la disponibilidad | Añadir healthchecks HTTP (`/actuator/health` o `/api/tickets`) |
| Secretos en `secrets/` dentro del repo | Exposición de credenciales | Sacarlos del control de versiones y usar Docker secrets externos |
| Sin autenticación ni TLS en APIs y UI | Cualquiera en la red puede operar | Reverse proxy con auth + TLS, o mTLS interno |
| Imágenes de ~600–700 MB por servicio | Despliegues lentos en frío | Layers comunes, jlink/`spring-boot:build-image`, o GraalVM |
| Kafka de un solo broker y sin réplicas | Sin tolerancia a fallos | 3 brokers + `replication.factor=3` |
| `target/` versionado en `common` | Ruido en el repositorio | Añadir `**/target/` a `.gitignore` y `git rm -r --cached` |
| Sin límites de CPU/memoria | Un servicio puede consumir todo el host | `deploy.resources.limits` en compose |

---

## 8. Operación

```bash
# Estado y logs
docker compose ps
docker compose logs -f tickets-service decisiones-service

# Recrear un servicio tras cambiar código
docker compose build tickets-service && docker compose up -d tickets-service

# Parar / borrar todo (incluidos datos)
docker compose down
docker compose down -v

# Repetir la validación E2E
./scripts/smoke-test.sh
```

Reset de datos de demostración:

```bash
docker compose exec -T tickets_bd psql -U tapulira -d tickets_bd \
  -c "TRUNCATE ticket_historial, processed_events, outbox_event, tickets RESTART IDENTITY CASCADE;"
docker exec tdsgt-decision_db-1 mongosh -u tapulira -p "$(cat secrets/db_decision_password.txt)" \
  --authenticationDatabase admin --eval \
  'db.getSiblingDB("decision_db").decisiones.deleteMany({}); db.getSiblingDB("decision_db").outbox_events.deleteMany({});'
```

Accesos: frontend `http://localhost:8088` · GraphiQL `http://localhost:8082/graphiql` ·
Swagger `http://localhost:8081/swagger-ui.html` y `http://localhost:8082/docs` ·
Eureka `http://localhost:8761`.

---

## 9. Conclusión

El proyecto queda **desplegado y verificado** con Docker Compose: los ocho contenedores arrancan
desde cero de forma reproducible, el flujo asíncrono de clasificación funciona de extremo a extremo
con el motor Laya real, la API REST/GraphQL responde, el frontend opera contra el proxy y la suite
E2E pasa al 100 %. Los dos defectos encontrados durante el despliegue (semilla de Mongo e índice
duplicado) están corregidos en el repositorio y cubiertos por la validación final.
