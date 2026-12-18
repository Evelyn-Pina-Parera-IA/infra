# Current state — Videoteca

> Última actualización: Tue Dec 15 2026.

## Último cambio — Corrección del 502 en la vista de películas (películas vía gateway)

### Causa raíz del 502 "Gateway no disponible"
El frontend (`services/frontend/server/utils/gateway.ts` línea 27) llama a `{NUXT_GATEWAY_URL}/api/v1/movies`. El gateway desplegado solo definía la ruta `/api/messages/** → lb://kafka`, por lo que `/api/v1/movies` devolvía 404; el frontend (`movies.get.ts`) atrapa el error y lanza 502 "Gateway no disponible".

Además, `movies` no se registraba en Eureka, así que incluso la ruta `lb://movies` (si existiera) devolvía 503 ("Unable to find instance").

### Correcciones aplicadas en código (y validadas compilando)
1. `services/gateway/src/main/resources/application.yml`: se añadió la ruta de películas:
   ```
   - id: movies
     uri: lb://movies
     predicates:
       - Path=/api/v1/movies/**
     filters:
       - RewritePath=/api/v1/movies(?<segment>/?.*), /api/movies$segment
   ```
   El rewrite mapea `/api/v1/movies` → `/api/movies`, que es el path real expuesto por `MovieController` en el servicio movies.
2. `services/movies/src/main/resources/application.yml`: se movió el bloque `eureka:` al nivel raíz (estaba anidado bajo `spring:`, convirtiéndose en `spring.eureka` e ignorado por el cliente Eureka).
3. `services/movies/pom.xml`: se añadió `dependencyManagement` con el BOM `spring-cloud-dependencies 2025.1.4` y la dependencia `spring-cloud-starter-netflix-eureka-client` en `<dependencies>` (antes faltaba por completo el cliente Eureka en el classpath de movies).

### Resultado de compilación
- gateway: `./mvnw -q -DskipTests -f services/gateway/pom.xml package` → OK (`gateway-1.0.0.jar`, 64 MB).
- movies: `./mvnw -q -DskipTests -f services/movies/pom.xml package` → OK (`movies-0.0.1-SNAPSHOT.jar`, 79 MB).

### Pendiente (requiere intervención del usuario: sudo para Docker)
Reconstruir imágenes y reiniciar contenedores:
    sudo docker compose up -d --build gateway movies
Luego verificar:
    curl -i http://127.0.0.1:8090/api/v1/movies   → 200 (proxy a movies /api/movies)
    curl -i http://127.0.0.1:3001/api/movies       → 200 listado de películas (sin 502)
    curl -s http://127.0.0.1:8761/eureka/apps      → MOVIES listado como UP
    curl -i http://127.0.0.1:8081/                 → 200 (UI de Kafka kafka-ui)

## Estado del stack (verificado por HTTP, Tue Dec 15 2026)
- eureka 8761 → 200 (registro: KAFKA UP, GATEWAY-SERVICE UP; MOVIES falta hasta el redeploy de arriba).
- gateway 8090 → responde; /api/movies → 500 (lb://movies sin instancia); /api/v1/movies → 404 (ruta aún no desplegada).
- movies 8083 → responde; GET /api/movies → 200 `{"message":"Películas endpoint","status":"ok"}`.
- frontend 3001 → responde (vista de películas aún con 502 hasta el redeploy del gateway).
- kafka-broker 9092 → UP.
- kafka-ui 8081 → UP (HTTP 200 en http://127.0.0.1:8081/).
- mariadb 3306, phpmyadmin 8080 → UP.
- notifications (standalone, host:8081) → health UP; proceso vivo (pid 25555); consumer Kafka en `videoteca-events`, group `videoteca-kafka-group`; inbound vacío hasta que se publique un evento.
- BD `videoteca`: tabla `pelicula` con 1000 filas, `genero` con 16 filas (verificado por JDBC desde el host).

## Limitación de acceso a Docker (sin cambios)
- /var/run/docker.sock: root:docker 0660; `alumne` no está en el grupo `docker` (GID 973, con contraseña en gshadow). `newgrp docker` falla ("Password: Invalid password"). Kernel 7.0.0-44-generic endurece `setgroups`. `sudo`/`pkexec`/`su` piden contraseña interactiva.
- Este agente no puede ejecutar `docker compose ps/logs/up` sin contraseña de sudo; el usuario gestiona el stack con `sudo`.

## Archivos relacionados
- Informe planissi: `docs/informes/PLANISSI_INFORME.md`
- Cambios sin commitear (working tree): `docker-compose.yaml`, `services/gateway/src/main/resources/application.yml`, `services/movies/src/main/resources/application.yml`, `services/movies/pom.xml`.
- Consumer Kafka (ya previo): `services/notifications/` (82 tests, JAR en `target/`, lanzado con `java -jar`).
