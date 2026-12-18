

# Architecture — Videoteca

> Última revisión: 2026-12-11. Consultar este archivo antes de tocar cualquier microservicio o el compose.

## Visión general

Stack de microservicios local orquestado con **Docker Compose** (`docker-compose.yaml` en la raíz).
Los microservicios Java son **Spring Boot 4 (Java 25)**; el frontend es **Nuxt 3**.
Todo se comunica en la red interna de Compose (`videoteca_default`); los puertos del host se exponen **solo en `127.0.0.1`** (nada a la LAN).

```
                         ┌──────────────────────────────┐
  navegador ───────────► │ frontend (Nuxt 3, :3001)     │
                         │  /api/movies (server-side)   │
                         └──────────────┬───────────────┘
                                        │ NUXT_GATEWAY_URL
                                        ▼
┌──────────────────────┐    lb://     ┌──────────────────────────────┐
│ eureka (:8761)       │◄────────────│ gateway (:8090→8080)         │
│ registro de servicios │             │ Spring Cloud Gateway WebFlux │
└──────────▲───────────┘              └───────┬──────────────┬───────┘
           │ se registran                    │              │
   ┌───────┼────────────┬────────────────────┘              │
   │       │            │                                    │
   ▼       ▼            ▼                                    ▼
 movies   actors     kafka-messaging                 (rutas gateway)
 :8083→8082 :8084→8081 :8082→8081
   │       │            │
   │       │            ▼
   │       │         kafka broker (:9092 host / :19092 interno, KRaft)
   ▼       ▼
mariadb (:3306)  +  phpmyadmin (:8080)  [gestor web de la BD]
```

## Tabla de servicios

| Servicio | Stack / imagen | Puerto interno | Puerto host | Roll | Healthcheck |
|----------|----------------|----------------|-------------|------|-------------|
| `mariadb` | `mariadb:11.8` | 3306 | 127.0.0.1:3306 | BD del proyecto (db `videoteca`) | `healthcheck.sh --connect --innodb_initialized` |
| `phpmyadmin` | `phpmyadmin/phpmyadmin:5.2` | 80 | 127.0.0.1:8080 | Gestor web de la BD | — |
| `kafka` | `apache/kafka:4.4.0` (KRaft, nodo único) | 9092/19092/9093 | 127.0.0.1:9092 | Broker de mensajería | `kafka-topics.sh --list` |
| `kafka-ui` | `provectuslabs/kafka-ui:v0.7.2` | 8080 | 127.0.0.1:8081 | Gestor web de Kafka (tópicos, consumidores, mensajes) | TCP `/dev/tcp` |
| `eureka` | Spring Boot 4.0.9 + Spring Cloud Netflix | 8761 | 127.0.0.1:8761 | Registro de servicios (standalone) | TCP `/dev/tcp` |
| `gateway` | Spring Boot 4.0.9 + Gateway WebFlux | 8080 | 127.0.0.1:8090 | API gateway (rutas `lb://`) | TCP `/dev/tcp` |
| `kafka-messaging` | Spring Boot 4.0.9 + Kafka | 8081 | 127.0.0.1:8082 | Producer/consumer de `videoteca-events` | TCP `/dev/tcp` |
| `movies` | Spring Boot 4.1.2 + WebMvc + JPA | 8082 | 127.0.0.1:8083 | CRUD de películas sobre la tabla de siembra `pelicula` (FK `genero`; `ddl-auto: none`) | TCP `/dev/tcp` |
| `actors` | Spring Boot 4.1.2 + WebMvc + JPA | 8081 | 127.0.0.1:8084 | CRUD de actores + filmografía | TCP `/dev/tcp` |
| `frontend` | Nuxt 3 (node ≥ 20) | 3001 | 127.0.0.1:3001 | Listado de películas (SSR) | — |
| `notifications` | Spring Boot 4.1.2 + Mail + Kafka — **NO está en el compose** | 8081 | — | Notificaciones inbound/outbound (stores en memoria, SMTP) + **consumer Kafka** del topic `videoteca-events` | — |

### Rutas del gateway (en `services/gateway/src/main/resources/application.yml`)

| Ruta pública | Destino (lb://) | Estado |
|--------------|-----------------|--------|
| `/api/messages/**` | `kafka` (kafka-messaging) | desplegado |
| `/api/v1/movies/**` | `movies` | definido en yml; pendiente redeploy de imagen gateway |
| `/api/v1/actors/**` | `actors` | pendiente (no definido aún en yml) |

- Prefijo de propiedades del gateway en Spring Cloud train 2025.1 (Oakwood): `spring.cloud.gateway.server.webflux.*` (no el clásico `spring.cloud.gateway.*`).
- La ruta de movies incluye un filtro `RewritePath` que mapea `/api/v1/movies` → `/api/movies` (path real de `MovieController` en el servicio movies).
- Existe un bloque **comentado** con la ruta futura `lb://videoteca` para `/api/videos/**`.

### Flujo frontend → datos

1. El navegador hace `GET /api/movies` contra el propio Nuxt (mismo origen; composable `useMovies()` → `useFetch('/api/movies')`).
2. El endpoint server-side `server/api/movies.get.ts` llama al gateway en `{NUXT_GATEWAY_URL}/api/v1/movies` (utilidad `server/utils/gateway.ts`), devolviendo **502 "Gateway no disponible"** si falla.
3. `NUXT_GATEWAY_URL` solo existe en el servidor Nuxt (runtime config `gatewayUrl`): en el compose es `http://gateway:8080`; fuera de Docker `http://localhost:8090` (ver `services/frontend/.env.example`). **La URL del gateway nunca se expone al navegador.**

### Comunicación entre microservicios

- **movies → mariadb**: la entidad `Movie` mapea la tabla de siembra `pelicula` y `Genero` la tabla `genero` (2026-12-01, contrato JSON `{id, titulo, anio_estreno, duracion_minutos, genero_id}` que consume el frontend). `ddl-auto: none` en runtime: el esquema lo gestiona `resources/mariadb/videoteca-simple.sql`. La tabla JPA legacy `movies` queda huérfana (no mapeada).
- **movies → actors**: cliente declarativo `ActorsClient` (`@HttpExchange`, `@GetExchange("/api/v1/actors")`) creado en `ActorsClientConfig`; URL por defecto `http://actors:8081` (variable `ACTORS_SERVICE_URL`).
- **Todos → eureka**: zona `defaultZone: http://eureka:8761/eureka/` (overridable con `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE`).
- **kafka-messaging → broker**: `KAFKA_BOOTSTRAP_SERVERS=kafka:19092` (listener INTERNAL) fijado en el compose; por defecto fuera de Docker `localhost:9092`.
- **notifications → broker**: consumer del topic `videoteca-events` (group `videoteca-kafka-group`); `KAFKA_BOOTSTRAP_SERVERS=localhost:9092` por defecto (listener EXTERNAL). Cada mensaje JSON recibido se registra como notificación inbound.
- **movies/actors → mariadb**: hostname `mariadb` de la red de Compose (variable `DB_HOST`).

### Kafka (broker)

- KRaft nodo único; roles `broker,controller`.
- Listeners: `EXTERNAL://localhost:9092` (host), `INTERNAL://kafka:19092` (red de Compose), `CONTROLLER://0.0.0.0:9093`.
- `kafka.topic.events: videoteca-events`; consumer group `videoteca-kafka-group`; producer `acks: all`, `retries: 3`.
- El consumer del microservicio solo hace `log` de cada mensaje (`MessageConsumerListener`).

### Eureka

- Standalone: `register-with-eureka: false`, `fetch-registry: false` (no se registra a sí mismo, no hay peers).
- Panel: `http://127.0.0.1:8761/`; registro: `http://127.0.0.1:8761/eureka/apps`.

## Docker

- Dockerfiles **multi-etapa** por servicio: build con Maven (JDK 25) → runtime `eclipse-temurin:25-jre` con usuario sin privilegios. Frontend: multi-etapa Nuxt, escucha en `NITRO_PORT=3001`.
- Healthchecks de los servicios Java por `bash -c 'exec 3<>/dev/tcp/...'` — la imagen temurin **no incluye curl ni wget**.
- Volumes nombrados persistentes: `mariadb_data` (`/var/lib/mysql`), `kafka_data` (`/var/lib/kafka/data`).
- Orden de arranque por `depends_on` con `condition: service_healthy` (p. ej. frontend → gateway → eureka; movies → mariadb + eureka).

## Fuera de Compose

- `services/notifications`: microservicio completo (API inbound/outbound en `/api/v1/notifications/*`, stores en memoria con eviction por `NOTIFICATIONS_STORE_MAX_SIZE` default 10000, envío SMTP con credenciales solo vía variables de entorno, health de mail desactivado, **consumer Kafka** del topic `videoteca-events` que registra cada mensaje JSON como notificación inbound). **No tiene servicio en `docker-compose.yaml`**; si se levanta, usar puerto distinto (en su yml usa 8081 porque en el host 8080 lo ocupa phpMyAdmin), desactivar/ajustar el health de mail y, si hay broker, fijar `KAFKA_BOOTSTRAP_SERVERS`.
- `docs/informes/`: informes de estado de verificaciones de Docker (convención del skill `planissi`).
- `.opencode/`: plugins, skills, reglas y commands de OpenCode (p. ej. plugin `telegram.js`, skill `planissi`).