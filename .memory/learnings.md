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
