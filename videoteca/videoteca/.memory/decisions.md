# Decisions — Videoteca

## 2026-12-11 — Consumer Kafka en el microservicio `notifications`

**Context.** El microservicio `notifications` recibe notificaciones inbound
vía HTTP `POST /inbound`. Se necesitaba que también pudiera recibir notificaciones
de forma asíncrona vía Kafka, consumiendo el topic `videoteca-events` que ya
utiliza el microservicio `kafka-messaging`.

**Decisión.**

1. Se añade `spring-boot-starter-kafka` y `spring-boot-starter-json` al
   `pom.xml` de `notifications`.
2. Se crea `KafkaProperties` (`@ConfigurationProperties(prefix="kafka")`) con
   `bootstrapServers`, `topic.events` y `consumer.groupId`.
3. Se crea `KafkaConfig` con `ConsumerFactory` (auto-commit, offset reset
   `earliest`) y `ConcurrentKafkaListenerContainerFactory`.
4. Se crea `InboundNotificationKafkaConsumer` con `@KafkaListener` que
   deserializa cada mensaje JSON a `InboundKafkaMessageDto` y delega a
   `InboundNotificationService.receive()`. El try/catch en el listener impide
   que un mensaje malformado bloquee el container; el error se loguea.
5. Se corrigen imports faltantes en `GlobalExceptionHandler` (bug
   preexistente: `ApiErrorResponseDto`, `ApiErrorDetailDto`, etc.).

**Consecuencias.**

- El consumer compite por el mismo group `videoteca-kafka-group` que el
  microservicio `kafka-messaging` (el que loggea los mensajes). Cada mensaje
  del topic se entrega a UN solo miembro del group.
- `notifications` no está en el `docker-compose.yaml`; si se levanta,
  sobreescribir `KAFKA_BOOTSTRAP_SERVERS` según el listener disponible.
- Boot 4 usa `tools.jackson.*` (Jackson 3.x) en lugar de
  `com.fasterxml.jackson.*` (Jackson 2.x); ver `learnings.md`.

## 2026-12-11 — Servidor MCP de memòria compartida (`/home/alumne/server`) connectat al projecte

**Context.** La carpeta `/home/alumne/server/` conté un servidor MCP stdio sense dependències
(`server.mjs` + `store.mjs`, "opencode-md-memory") que expose memòries en Markdown
(format `shared-memory-v1`) amb les eines `memory_search`, `memory_list`, `memory_read`,
`memory_write` i `memory_update`. L'antic servidor MCP basat a la BD (eines `read_memory`,
`write_memory`, … sobre les taules `pelicula`, `actor`, `director`, `genero`, `pelicula_actor`)
que també vivia a aquesta carpeta va ser retirat el 2026-12-11 (versió antiga a la paperera).

**Decisió.**

1. El servidor queda registrat a `opencode.json` del **projecte** (no global) sota
   `mcp.servers.videoteca`, amb:
   - `command: ["node", "/home/alumne/server/server.mjs"]`
   - `environment.MEMORY_ROOT=/home/alumne/Downloads/videoteca/videoteca/.memory`
   - `protocol: "legacy"` (el servidor parla el protocol MCP `2025-03-26`; evitar la
     sondeja de la revisió 2026-07-28).
2. Les memòries d'aquest projecte s'escriuen amb `project = "videoteca"` i es guarden a
   `.memory/videoteca/<categoria>/<uuid>.md` (categories: `architecture`, `decision`,
   `solution`, `failure`, `convention`, `task_state`), dins del repositori.
3. S'ha conservat l'entrada global `mcp.servers.videoteca` de
   `~/.config/opencode/opencode.jsonc` (sense `MEMORY_ROOT`; per defecte
   `/home/alumne/.memory`) perquè altres projectes puguin usar el mateix servidor.
   En aquest projecte l'entrada de projecte la **substitueix completa** (mateix nom,
   precedència més alta).

**Conseqüències.**

- Ja no hi ha accés a la BD via MCP (l'antic servidor DB va ser retirat). Per a dades
  de MariaDB continua servint el plugin `movies` (eina `search-by-name`) o la connexió
  directa a la BD (veure `databases.md`).
- `memory_update` requereix llegir abans i passar `expected_version` (versió optimista).
- Verificat el 2026-12-11: `opencode mcp list` → `✓ videoteca connected`; prova de
  humo completa (write → read → update → search → list) i primera memòria real creada
  a `.memory/videoteca/decision/`.
