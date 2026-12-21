# Learnings — Videoteca

## 2026-12-11 — Spring Boot 4 usa Jackson 3.x (`tools.jackson.*`), no Jackson 2.x

**Contexto.** Al implementar el consumer Kafka en `notifications`, se intentó
inyectar `com.fasterxml.jackson.databind.ObjectMapper` (Jackson 2.x). El
compilador no lo encontraba: en Spring Boot 4, la autoconfiguración de Jackson
usa el módulo `tools.jackson.core:jackson-databind` 3.x (proyecto Eclipse
Jakarta), con el paquete `tools.jackson.databind.*`.

**Solución.**

- Importar `tools.jackson.databind.ObjectMapper` en lugar de
  `com.fasterxml.jackson.databind.ObjectMapper`.
- Asegurar que `spring-boot-starter-json` (o `spring-boot-starter-web`, que lo
  trae transitivamente vía `spring-boot-starter-jackson`) esté en el classpath.
- El bean auto-configurado es de tipo `tools.jackson.databind.ObjectMapper`.

**Evidencia.** `mvnw dependency:tree` en `notifications` muestra
`spring-boot-starter-json → spring-boot-jackson → tools.jackson.core:jackson-databind:3.1.7`.
Verificado el 2026-12-11.

## 2026-12-11 — Plugin memoria-compartida: memoria persistente inter-sesiones

**Contexto.** Se necesitaba un mecanismo para compartir memoria persistente entre diferentes sesiones de IA y agentes del proyecto videoteca, sin bases de datos ni servicios adicionales.

**Decisión.** Se desarrolló e instaló el plugin `memoria-compartida` en `.opencode/plugins/memoria-compartida.ts` basado en la API oficial de OpenCode v2 (`@opencode/plugin`).

**Detalles de implementación:**

1. **Almacenamiento:** ficheros `.md` exclusivamente en `.memory/<proyecto>/<categoria>/<uuid>.md`, formato `shared-memory-v1` (compatible con el servidor MCP de `/home/alumne/server/`). No se usa ninguna base de datos.

2. **Recuperación automática (hook):** `ctx.session.hook("context")` se dispara antes de que el agente resuelva la tarea. Identifica el proyecto y la tarea actual, busca recuerdos relevantes por palabras clave en `.memory/*`, y los incorpora al system prompt (máx. 5 recuerdos).

3. **Aprendizaje automático (evento):** `ctx.event.subscribe()` filtra eventos `session.execution.succeeded`. Cuando una tarea finaliza correctamente, analiza el trabajo con el modelo de lenguaje y crea recuerdos MD estructurados en la categoría correspondiente (decision, failure, solution, convention). Descarta información trivial o duplicada.

4. **Memoria compartida:** todos los agentes y subagentes acceden a los mismos ficheros `.md` en `.memory/`, por lo que la memoria es compartida y persistente entre sesiones.

5. **Integración MCP:** el plugin usa el mismo formato de fichero que el servidor MCP de memoria, por lo que ambos leen/escriben los mismos recuerdos. Se verifica la presencia del servidor MCP `videoteca` mediante `ctx.mcp.list()`.

**Campos de cada recuerdo:** id, título, categoría, contenido, fecha, hora, validación (pendiente/verificado/rechazado).

**Categorías:** architecture, decision, solution, failure, convention, task_state.

## 2026-12-15 — Bug: movies no se registra en Eureka (causa del 503 en lb://movies)

**Contexto.** La vista de películas del frontend devolvía 502 "Gateway no disponible". El registro de Eureka solo contenía KAFKA y GATEWAY-SERVICE; faltaba MOVIES.

**Causa (dos factores):**
1. `services/movies/src/main/resources/application.yml` tenía el bloque `eureka:` indentado (2 espacios) dentro de `spring:`, quedando como `spring.eureka.client...`, ignorado por el cliente Eureka.
2. `services/movies/pom.xml` no declaraba `spring-cloud-starter-netflix-eureka-client` ni el BOM de Spring Cloud, por lo que el cliente Eureka ni siquiera estaba en el classpath de movies.

**Solución:**
- Mover `eureka:` al nivel raíz de `application.yml` (mismo nivel que `spring:`).
- Añadir `dependencyManagement` con el BOM `spring-cloud-dependencies 2025.1.4` y la dependencia `spring-cloud-starter-netflix-eureka-client` en `<dependencies>` de `movies/pom.xml`.

**Evidencia.** Ambos servicios recompilados OK con `./mvnw -q -DskipTests package`. Pendiente `sudo docker compose up -d --build gateway movies` para desplegar.

## 2026-12-18 — Añadido servicio kafka-ui al docker compose

**Contexto.** Se necesitaba una interfaz web para inspeccionar tópicos, consumidores y mensajes de Kafka en el stack local de videoteca.

**Decisión.** Añadir el servicio `kafka-ui` (imagen `provectuslabs/kafka-ui:v0.7.2`) al `docker-compose.yaml`, conectado al listener INTERNAL del broker (`kafka-broker:19092`), exponido en `127.0.0.1:8081:8080` (solo localhost, sin exponer a LAN), con `depends_on` del broker en `service_healthy` y healthcheck TCP (`/dev/tcp/127.0.0.1/8080`) porque la imagen no incluye curl/wget.

**Detalles.**
- Variables de entorno: `KAFKA_CLUSTERS_0_NAME=local`, `KAFKA_CLUSTERS_0_BOOTSTRAPSERVERS=kafka-broker:19092`.
- Puerto host `127.0.0.1:8081` no colisiona con ningún otro puerto del stack (kafka usa `8082:8081`).
- `architecture.md` actualizado con la fila de `kafka-ui` en la tabla de servicios.

**Pendiente (requiere intervención del usuario: sudo para Docker).**
Reiniciar el contenedor: `sudo docker compose up -d kafka-ui`.
Verificar: `curl -i http://127.0.0.1:8081/` → 200 (UI de Kafka).

## 2026-12-21 — Añadido servicio notifications al docker compose

**Contexto.** El microservicio `notifications` corría standalone (fuera del compose)
en el host, pero no estaba gestionado por Docker Compose y no se levantaba
automáticamente con el stack.

**Decisión.** Añadir `notifications` como servicio en `docker-compose.yaml`:

1. Creado `services/notifications/Dockerfile` siguiendo el patrón multi-etapa de los
   otros servicios (build Maven JDK 25 → runtime `eclipse-temurin:25-jre` con usuario
   sin privilegios).
2. Añadido al `docker-compose.yaml` con:
   - Puerto host `127.0.0.1:8084` → contenedor `8081` (el 8081 lo ocupa kafka-ui en el host).
   - `KAFKA_BOOTSTRAP_SERVERS=kafka-broker:19092` (listener INTERNAL del broker).
   - `depends_on` del broker con `condition: service_healthy`.
   - Healthcheck TCP (`/dev/tcp/127.0.0.1/8081`) porque la imagen temurin no trae curl/wget.
3. Eliminado `README.md` que se había creado por error al mover archivos (no formaba parte del proyecto original).
4. `.memory/architecture.md` actualizado: `notifications` ahora aparece en la tabla de servicios y se eliminó de la sección "Fuera de Compose".

**Pendiente (requiere intervención del usuario: sudo para Docker).**
Desplegar: `sudo docker compose up -d --build notifications`.
Verificar: `curl -i http://127.0.0.1:8084/actuator/health` → UP.

## 2026-12-21 — Flujo movies → Kafka → notifications (email al crear película)

**Contexto.** Se requería que al añadir una película en `movies` se publicara un evento
en el topic Kafka `videoteca-events` y que `notifications` lo consumiera para enviar
un email con los datos de la película (título, año y fecha de alta).

**Decisión.** Implementar el flujo completo en ambos microservicios:

1. `movies` (producer):
   - Añadida dependencia `spring-boot-starter-kafka` y `spring-boot-starter-json` a `pom.xml`.
   - Creado `event/MovieAddedEvent` (record con tipo, peliculaId, titulo, anio, fechaAlta).
   - Creado `event/MovieEventProducer` con `KafkaTemplate` para publicar al topic.
   - Creado `config/KafkaProperties` y `config/KafkaConfig` (bean `KafkaTemplate`, acks=all, retries=3).
   - Creado `dto/MovieCreateRequest` y `repository/MovieRepository` (JDBC sobre tabla `pelicula`).
   - `MovieController` expone `POST /api/movies`: guarda en MariaDB y publica el evento Kafka.
   - `application.yml`: bloque `kafka:` con `bootstrap-servers` y `topic.events`.
   - `docker-compose.yaml`: variables `KAFKA_BOOTSTRAP_SERVERS=kafka-broker:19092` y `KAFKA_TOPIC_EVENTS=videoteca-events`; `depends_on` de kafka-broker.

2. `notifications` (consumer + email):
   - Creado `event/MovieAddedEvent` (record duplicado, mismo formato, para deserialización local).
   - Modificado `service/InboundNotificationKafkaConsumer`: al recibir un evento tipo `PELICULA_AÑADIDA`, llama a `OutboundNotificationService.send()` con email al destinatario configurado (`notifications.email.to`). Otros mensajes siguen el flujo inbound genérico.
   - `application.yml`: bloque `spring.kafka.bootstrap-servers` y `consumer.group-id`; bloque `notifications.email.to`.
   - `docker-compose.yaml`: variable `NOTIFICATIONS_EMAIL_TO`.

**Problemas resueltos durante la implementación:**
- `KAFKA_ADVERTISED_LISTENERS` del broker apuntaba a `kafka:19092` (nombre del servicio `kafka-messaging` en vez del broker `kafka-broker`); corregido a `kafka-broker:19092`.
- `KAFKA_CONTROLLER_QUORUM_VOTERS` usaba `localhost:9093` (no resoluble desde otros contenedores); corregido a `kafka-broker:9093`.
- Dos bloques `spring:` duplicados en `application.yml` de notifications; fusionados en uno.
- Placeholder `${kafka.consumer.group-id}` en `@KafkaListener` no existía (se movió a `spring.kafka.consumer.group-id`); corregido el listener.

**Resultado verificado:**
- `POST http://127.0.0.1:8083/api/movies` → 201 con id de película creada.
- `notifications` recibe el evento por Kafka y registra: "Email enviado por película añadida: id=1004, titulo=Interestelar, anio=2014, fecha=..., to=...".
- Como `notifications` y `kafka-messaging` comparten el group `videoteca-kafka-group`, cada mensaje se entrega a uno solo de los dos (comportamiento estándar de consumer groups de Kafka).

**Pendiente (requiere intervención del usuario: sudo para Docker).**
Todo ya desplegado. Emails se envían realmente a través de MailHog (SMTP en `mailhog:1025`, UI web en `http://127.0.0.1:8025`). Para producción externa, sustituir MailHog por un servidor SMTP real y configurar `SPRING_MAIL_HOST/PORT/USERNAME/PASSWORD`.

## 2026-12-21 — Servidor SMTP MailHog añadido al compose

**Contexto.** Las notificaciones por email se registraban como FAILED porque no había servidor SMTP configurado.

**Decisión.** Añadir `mailhog/mailhog:v1.0.1` al `docker-compose.yaml`:
- SMTP en `127.0.0.1:1025` (contenedor 1025)
- UI web en `127.0.0.1:8025` (contenedor 8025)
- `notifications` configurado con `SPRING_MAIL_HOST=mailhog`, `SPRING_MAIL_PORT=1025` y `NOTIFICATIONS_EMAIL_TO=peliculas@videoteca.local`
- `depends_on` de `mailhog` con `condition: service_started`

**Resultado verificado:**
- Email enviado con status SENT al crear película "Interestelar" (id=1006)
- Email capturado en MailHog: Para=peliculas@videoteca.local, Asunto="Nueva película añadida: Interestelar", Cuerpo con título/año/fecha

## 2026-12-15 — Bug 502 del frontend: gateway sin ruta de películas y path /api/v1 vs /api/movies

**Contexto.** `services/frontend/server/utils/gateway.ts` llama a `{gateway}/api/v1/movies` (línea 27). El gateway desplegado solo definía `/api/messages/** → lb://kafka`, así que `/api/v1/movies` devolvía 404; `movies.get.ts` atrapa el error y lanza 502 "Gateway no disponible".

**Solución.** Añadir en `services/gateway/src/main/resources/application.yml`:
```
- id: movies
  uri: lb://movies
  predicates:
    - Path=/api/v1/movies/**
  filters:
    - RewritePath=/api/v1/movies(?<segment>/?.*), /api/movies$segment
```
El `RewritePath` mapea `/api/v1/movies` → `/api/movies`, el path real expuesto por `MovieController` en movies.

**Nota de compatibilidad.** Spring Cloud Gateway train 2025.1 (Oakwood) usa el prefijo `spring.cloud.gateway.server.webflux.*` para las rutas (no el clásico `spring.cloud.gateway.*`). Por defecto, cuando una instancia no se encuentra via `lb://`, se devuelve 503 (configurable a 404 con `spring.cloud.gateway.loadbalancer.use404=true`).

**Archivos relacionados:**
- `.opencode/plugins/memoria-compartida.ts` — código del plugin
- `.memory/videoteca/decision/69f92c8e-e601-46e7-94fd-4ed92ca5f7be.md` — memoria de decisión del plugin
