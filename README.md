# Plan de Estudio/Creación: Trazabilidad de Decisiones para un Sistema de Gestión de Tickets

## 📋 Resumen del Proyecto

**Nombre:** Sistema de Trazabilidad de Decisiones para Gestión de Tickets

**Descripción:** Sistema que automatiza la clasificación y priorización de tickets de soporte usando IA local, con arquitectura políglota (PostgreSQL + MongoDB), comunicación asíncrona vía Kafka, y APIs REST/GraphQL.

**Stack:** Spring Boot 3.2, PostgreSQL 16, MongoDB 7, Apache Kafka 3.6, GraphQL, Docker Compose, IA local (jevos/Laya), Floci (emulador AWS).

**Duración:** 4 semanas (dedicación parcial: 2-3 h/día)

---

## 🎯 Semana 1: Infraestructura y Esqueleto de Microservicios

### ¿Qué debes aprender?
- **Docker Compose**: orquestación de múltiples servicios (PostgreSQL, MongoDB, Kafka, Floci) en un solo archivo `docker-compose.yml`.
- **Kafka básico**: conceptos de topics, producers, consumers, y cómo configurar un broker local.
- **Estructura multi-módulo en Spring Boot**: crear un proyecto padre con módulos para cada microservicio.
- **Conexión a PostgreSQL y MongoDB desde Spring Boot**: configuración de `application.yml` y dependencias en `pom.xml`.

### ¿Qué debes hacer?
1. Crear el archivo `docker-compose.yml` con los siguientes servicios:
   - PostgreSQL 16 (puerto 5432, base de datos `tickets_db`).
   - MongoDB 7 (puerto 27017, base de datos `decisiones_db`).
   - Apache Kafka 3.6 (puerto 9092) + Zookeeper (puerto 2181).
   - Floci (simulando S3 y SQS).
2. Crear la estructura de proyecto Maven/Gradle multi-módulo:
   - `tickets-service` (Spring Boot + JPA + REST).
   - `decisiones-service` (Spring Boot + MongoDB + GraphQL).
   - `common` (opcional: DTOs compartidos, si es necesario).
3. Configurar las conexiones a bases de datos en cada microservicio y verificar que arrancan correctamente.
4. Crear los topics de Kafka necesarios: `ticket.creado` y `decision.completada`.
5. Verificar que todos los servicios levantan con `docker-compose up` y que los microservicios se conectan a sus respectivas bases de datos.

### 🔍 Pistas para investigar
- Docker Compose: usa `depends_on` para asegurar que Kafka arranque después de Zookeeper.
- Kafka: para crear topics manualmente, usa `kafka-topics.sh --create --topic ticket.creado --bootstrap-server localhost:9092`.
- Spring Boot: usa `spring-boot-starter-data-jpa` para PostgreSQL y `spring-boot-starter-data-mongodb` para MongoDB.
- Floci: revisa su documentación para configurar los servicios S3 y SQS simulados.

### ✅ Checklist Semana 1
- [ ] `docker-compose.yml` funcional con PostgreSQL, MongoDB, Kafka y Floci.
- [ ] Estructura multi-módulo creada y compilando.
- [ ] Ambos microservicios arrancan y se conectan a sus bases de datos.
- [ ] Topics de Kafka creados (`ticket.creado` y `decision.completada`).
- [ ] Commit inicial con la infraestructura base.

---

## 🎯 Semana 2: Servicio de Tickets (REST + JPA + Kafka Producer)

### ¿Qué debes aprender?
- **Spring Data JPA**: creación de entidades, repositorios y operaciones CRUD.
- **API REST con Spring Boot**: `@RestController`, `@PostMapping`, `@GetMapping`, `@RequestBody`.
- **Kafka Producer en Spring Boot**: uso de `KafkaTemplate` para publicar eventos.
- **Patrón DTO**: separar la entidad JPA del objeto que se envía por Kafka.

### ¿Qué debes hacer?
1. Crear la entidad `Ticket` en PostgreSQL con los campos:
   - `id` (Long, autoincremental).
   - `texto` (String, contenido del ticket).
   - `categoria` (String, inicialmente null).
   - `urgencia` (Integer, inicialmente null).
   - `estado` (String: `PENDIENTE`, `PROCESADO`).
   - `fechaCreacion` (LocalDateTime).
2. Implementar el repositorio `TicketRepository` extendiendo `JpaRepository`.
3. Crear la capa de servicio:
   - Interfaz `TicketService` con métodos `crearTicket`, `obtenerTicket`, `actualizarTicket`.
   - Implementación `TicketServiceImpl` con la lógica de negocio.
4. Crear el controlador REST:
   - `POST /api/tickets`: recibe un ticket, lo guarda en PostgreSQL y publica un evento `ticket.creado` en Kafka.
   - `GET /api/tickets/{id}`: obtiene un ticket por ID.
   - `GET /api/tickets`: lista todos los tickets.
5. Configurar el `KafkaTemplate` para publicar eventos en el topic `ticket.creado` con el payload del ticket (ID, texto, fecha).
6. Probar con Postman:
   - Crear un ticket y verificar que se guarda en PostgreSQL.
   - Verificar que el evento llega al topic `ticket.creado` (usando `kafka-console-consumer`).

### 🔍 Pistas para investigar
- JPA: usa `@Entity`, `@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)`.
- Kafka Producer: configura `spring.kafka.producer.bootstrap-servers=localhost:9092` en `application.yml`.
- Para enviar objetos como JSON, usa `JsonSerializer` en la configuración de Kafka.
- Usa `@Transactional` en el servicio para asegurar consistencia.

### ✅ Checklist Semana 2
- [ ] Entidad `Ticket` creada y mapeada a PostgreSQL.
- [ ] Repositorio JPA funcional.
- [ ] Capa de servicio implementada (interfaz + implementación).
- [ ] Endpoint `POST /api/tickets` funcional (guarda en BD + publica en Kafka).
- [ ] Endpoint `GET /api/tickets/{id}` funcional.
- [ ] Evento `ticket.creado` verificado en Kafka.
- [ ] Commit con el Servicio de Tickets completo.

---

## 🎯 Semana 3: Servicio de Decisiones (GraphQL + MongoDB + Kafka Consumer + IA Local)

### ¿Qué debes aprender?
- **GraphQL con Spring Boot**: configuración de `graphql-spring-boot-starter`, creación de esquemas y resolvers.
- **Spring Data MongoDB**: entidades documentales y repositorios reactivos o imperativos.
- **Kafka Consumer en Spring Boot**: uso de `@KafkaListener` para consumir eventos.
- **Integración de IA local**: invocación de un modelo local (jevos/Laya) como sidecar o dependencia Java.

### ¿Qué debes hacer?
1. Crear el documento `Decision` en MongoDB con los campos:
   - `id` (String, auto-generado).
   - `ticketId` (Long, referencia al ticket en PostgreSQL).
   - `categoria` (String: `soporte`, `ventas`, `facturación`).
   - `urgencia` (Integer: 1-5).
   - `probabilidad` (Double: confianza de la decisión).
   - `fechaDecision` (LocalDateTime).
2. Implementar el repositorio `DecisionRepository` extendiendo `MongoRepository`.
3. Crear la capa de servicio:
   - Interfaz `DecisionService` con métodos `decidirTicket`, `obtenerDecision`.
   - Implementación `DecisionServiceImpl` que invoca al `DecisionEngine`.
4. Crear la clase `DecisionEngine`:
   - Encapsula la lógica de invocación al modelo local (jevos/Laya).
   - Método `decidir(String texto)` que retorna `{ categoria, urgencia, probabilidad }`.
   - Si el modelo es un sidecar, invócalo vía HTTP (ej. `http://localhost:5000/decidir`).
   - Si es una dependencia Java, instancia la clase directamente.
5. Configurar el esquema GraphQL:
   - Query: `obtenerDecision(ticketId: ID): Decision`.
   - Mutation: `decidirTicket(texto: String!): Decision`.
6. Implementar el resolver GraphQL que llama al `DecisionService`.
7. Configurar el Kafka Consumer:
   - `@KafkaListener(topics = "ticket.creado", groupId = "decisiones-group")`.
   - Al recibir un evento, extrae el `ticketId` y el `texto`, invoca a `DecisionEngine`, guarda la decisión en MongoDB, y publica un evento `decision.completada` en Kafka.
8. Probar:
   - Enviar un ticket desde el Servicio de Tickets.
   - Verificar que el Servicio de Decisiones consume el evento, toma una decisión, la guarda en MongoDB y publica `decision.completada`.
   - Probar la mutation GraphQL directamente con Postman/GraphiQL.

### 🔍 Pistas para investigar
- GraphQL: usa `graphql-spring-boot-starter` y `graphql-java-tools`. Define el esquema en `src/main/resources/graphql/schema.graphqls`.
- Kafka Consumer: configura `spring.kafka.consumer.group-id` y `spring.kafka.consumer.auto-offset-reset=earliest`.
- Para la IA local: si usas un sidecar, añádelo al `docker-compose.yml` como un servicio adicional.
- MongoDB: usa `@Document`, `@Id` para el ID auto-generado.

### ✅ Checklist Semana 3
- [ ] Documento `Decision` creado y mapeado a MongoDB.
- [ ] Repositorio MongoDB funcional.
- [ ] Capa de servicio implementada (interfaz + implementación).
- [ ] `DecisionEngine` integrado con el modelo local (jevos/Laya).
- [ ] Esquema GraphQL definido (Query + Mutation).
- [ ] Resolver GraphQL funcional.
- [ ] Kafka Consumer configurado y consumiendo `ticket.creado`.
- [ ] Evento `decision.completada` publicado en Kafka.
- [ ] Commit con el Servicio de Decisiones completo.

---

## 🎯 Semana 4: Integración Final, Pruebas End-to-End y Documentación

### ¿Qué debes aprender?
- **Kafka Consumer en el Servicio de Tickets**: consumir `decision.completada` y actualizar PostgreSQL.
- **Pruebas de integración**: verificar el flujo completo ticket → decisión → actualización.
- **Documentación técnica**: README, diagramas de arquitectura, y guía de despliegue.
- **Floci (opcional)**: emular S3 para almacenar informes de decisiones y SQS para notificaciones.

### ¿Qué debes hacer?
1. Implementar el Kafka Consumer en el Servicio de Tickets:
   - `@KafkaListener(topics = "decision.completada", groupId = "tickets-group")`.
   - Al recibir el evento, actualiza el ticket en PostgreSQL con `categoria` y `urgencia`.
   - Cambia el `estado` del ticket a `PROCESADO`.
2. Probar el flujo completo end-to-end:
   - Crear un ticket vía `POST /api/tickets`.
   - Verificar que se guarda en PostgreSQL con estado `PENDIENTE`.
   - Verificar que el Servicio de Decisiones consume el evento, decide, guarda en MongoDB y publica `decision.completada`.
   - Verificar que el Servicio de Tickets consume `decision.completada` y actualiza el ticket en PostgreSQL.
   - Consultar el ticket vía `GET /api/tickets/{id}` y verificar que tiene categoría y urgencia.
3. (Opcional) Integrar Floci:
   - Almacenar un informe de decisión en S3 (simulado) cada vez que se toma una decisión.
   - Enviar una notificación a SQS (simulado) cuando un ticket es procesado.
4. Documentar el proyecto:
   - `README.md`: descripción, stack, instrucciones de despliegue, ejemplos de uso.
   - Diagrama de arquitectura (puede ser ASCII o una imagen).
   - `docs/api.md`: documentación de endpoints REST y GraphQL.
5. Crear pruebas de integración (opcional pero recomendado):
   - Test que verifique el flujo completo usando `@SpringBootTest` y `Testcontainers` (si hay tiempo).
6. Commit final con todo el proyecto integrado.

### 🔍 Pistas para investigar
- Kafka Consumer en Tickets: asegúrate de que el `groupId` sea diferente al del Servicio de Decisiones.
- Para actualizar PostgreSQL desde el consumer, usa el `TicketService` inyectado.
- Floci: revisa su documentación para configurar el SDK de AWS apuntando a `http://localhost:4566` (o el puerto que uses).
- Documentación: usa Markdown y herramientas como `draw.io` o `PlantUML` para diagramas.

### ✅ Checklist Semana 4
- [ ] Kafka Consumer en Tickets configurado y consumiendo `decision.completada`.
- [ ] Ticket actualizado en PostgreSQL con categoría y urgencia.
- [ ] Flujo end-to-end probado y funcional.
- [ ] (Opcional) Floci integrado para S3 y SQS.
- [ ] `README.md` completo con instrucciones de despliegue.
- [ ] Diagrama de arquitectura incluido.
- [ ] Documentación de APIs (REST + GraphQL).
- [ ] Commit final con el proyecto completo.

---

## 📊 Resumen de Entregables por Semana

| Semana | Entregable Principal | Entregables Secundarios |
|--------|---------------------|------------------------|
| 1 | Infraestructura Docker + Esqueleto de microservicios | `docker-compose.yml`, estructura multi-módulo, topics de Kafka |
| 2 | Servicio de Tickets (REST + JPA + Kafka Producer) | Entidad `Ticket`, endpoints REST, evento `ticket.creado` |
| 3 | Servicio de Decisiones (GraphQL + MongoDB + Kafka Consumer + IA) | Documento `Decision`, esquema GraphQL, evento `decision.completada` |
| 4 | Integración final + Documentación | Consumer en Tickets, flujo end-to-end, README, diagramas |

---

## 🛠️ Herramientas y Recursos Recomendados

- **Docker Compose**: [Documentación oficial](https://docs.docker.com/compose/)
- **Spring Boot + Kafka**: [Spring for Apache Kafka](https://spring.io/projects/spring-kafka)
- **GraphQL + Spring Boot**: [GraphQL Java Tools](https://github.com/graphql-java-kickstart/graphql-java-tools)
- **MongoDB + Spring Data**: [Spring Data MongoDB](https://spring.io/projects/spring-data-mongodb)
- **jevos (IA local)**: [GitHub - feder-cr/jev](https://github.com/feder-cr/jev)
- **Laya (IA local)**: [HuggingFace - Laya](https://huggingface.co/convai-innovations/laya)
- **Floci (emulador AWS)**: [Floci.io](https://floci.io/)
- **Ejemplo Spring Boot + Kafka + PostgreSQL + MongoDB**: [GitHub - JUkhan/spring-boot-kafka](https://github.com/JUkhan/spring-boot-kafka)