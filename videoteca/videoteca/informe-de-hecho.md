# Informe de hecho — Proyecto Videoteca (Fase 1 del arnés)

**Fecha:** 23/11/2026
**Método:** inspección estática en solo lectura (lectura de archivos, `git` en solo lectura, `grep`/`find`/`ls`). Ningún hecho está inferido: cada uno incluye su prueba (comando ejecutado o fichero con línea).
**Leyenda de estados:** `OK` · `FALLO` · `SIN MEDIR`

---

## 1. Repositorios — estado y coherencia

| # | Hecho | Prueba | Estado |
|---|-------|--------|--------|
| 1.1 | Existe **un único** repositorio git: `/home/alumne` (raíz del workspace). No hay ningún `.git` anidado en el proyecto videoteca ni en ningún servicio | `git -C …/videoteca rev-parse --show-toplevel` → `/home/alumne`; `find /home/alumne/videoteca -name .git` → 0 resultados | OK (medido) |
| 1.2 | El repositorio tiene **0 commits** | `git log` → `fatal: your current branch 'master' does not have any commits yet` | FALLO |
| 1.3 | **0 archivos versionados**; todo el proyecto aparece como untracked (`?? videoteca/`) | `git ls-files \| wc -l` → 0; `git status --porcelain -- videoteca/` → `?? videoteca/` | FALLO |
| 1.4 | Sin remotos, sin tags, sin stashes | `git remote -v` → vacío; `git tag` → vacío; `git stash list` → vacío | OK (medido) |
| 1.5 | No existe `.gitignore` en la raíz del proyecto ni en `actor`, `eureka`, `gateway`, `kafka`; sí existe en `movie`, `notification` y `frontend` | `ls` de cada directorio; contenido de los 3 existentes | FALLO |
| 1.6 | La regla de gobernanza "los microservicios deben estar dentro de `videoteca/services`" se cumple: los 7 servicios (`actor`, `movie`, `notification`, `eureka`, `gateway`, `kafka`, `frontend`) están allí; sus nombres no llevan prefijos/sufijos | `ls services/` + `agents.md` (líneas 9–14) | OK |
| 1.7 | Los 6 servicios Java usan el package `cat.politecnicllevant.videoteca.*`, el que exige `agents.md` | `find …/src/main/java -type d` en cada servicio | OK |

## 2. Coherencia entre artefactos

| # | Hecho | Prueba | Estado |
|---|-------|--------|--------|
| 2.1 | `docker-compose.yaml` declara 4 contextos de build (`eureka`, `gateway`, `kafka`, `frontend`); **los 4 tienen `Dockerfile`** y cada `depends_on` apunta a un servicio definido | `ls services/*/Dockerfile` → 4 ficheros; lectura de `docker-compose.yaml` | OK |
| 2.2 | `actor`, `movie` y `notification` **no están en `docker-compose.yaml` y no tienen `Dockerfile`** (no forman parte del stack Docker) | `docker-compose.yaml` (líneas 13–181, servicios declarados: mariadb, phpmyadmin, kafka-broker, eureka, gateway, kafka, frontend); `ls` de los 3 directorios | FALLO (si el stack se esperaba completo) / hecho medido |
| 2.3 | **Tres servicios declaran el mismo puerto 8081** por defecto: `actor` (yml l.28), `kafka` (yml l.8) y `notification` (yml l.15) | `application.yml` de cada servicio, sección `server.port` | FALLO |
| 2.4 | El frontend llama a `GET {gateway}/api/movies`, pero el gateway **solo define la ruta `Path=/api/messages/**`** (→ `lb://kafka`). No existe ninguna ruta `/api/movies/**` | `services/frontend/server/utils/gateway.ts` l.27; `services/gateway/src/main/resources/application.yml` l.20–25 | FALLO |
| 2.5 | El microservicio `movie` expone `/api/v1/movies`, **no** `/api/movies`: aunque el gateway tuviera la ruta, el path del contrato frontend no coincide | `MovieController.java` l.29 (`@RequestMapping("/api/v1/movies")`); contrato esperado en `frontend/README.md` l.35 | FALLO |
| 2.6 | El `frontend/README.md` lo declara explícitamente: "Actualment la ruta de pel·lícules al gateway encara no és activa" | `services/frontend/README.md` l.23–28 | OK (la documentación reconoce la brecha) |
| 2.7 | Solo `kafka` y `gateway` dependen de `spring-cloud-starter-netflix-eureka-client`; `actor`, `movie` y `notification` **no se registran en Eureka** | `grep <artifactId> pom.xml` en cada servicio | hecho medido |
| 2.8 | Coexisten **dos versiones de Spring Boot**: 4.0.9 (`eureka`, `gateway`, `kafka`) y 4.1.2 (`actor`, `movie`, `notification`); y dos versiones de artifact: `1.0.0` vs `0.0.1-SNAPSHOT` | `pom.xml` de cada servicio (`<parent><version>`, `<version>`) | FALLO |
| 2.9 | `movie/README.md` describe la estructura `java/com/videoteca/movies`, pero el código real está en `cat/politecnicllevant/videoteca/movie` (y el `groupId` del pom es `com.videoteca`) | `movie/README.md` l.25; `movie/pom.xml` l.15; árbol real del servicio | FALLO |
| 2.10 | `kafka/README.md` describe carpetas `producer/` y `consumer/` bajo `com/videoteca/kafka`; el código real está en `cat/…/kafka/service/` (`MessageProducerService.java`, `MessageConsumerListener.java`) | `kafka/README.md` l.13–23; `find services/kafka/src/main/java -name '*.java'` | FALLO |
| 2.11 | `notification/README.md` indica paquete `com.videoteca.notifications`, `cd notifications` y jar `notifications-0.0.1-SNAPSHOT.jar`; lo real es paquete `cat.politecnicllevant.videoteca.notification`, directorio `notification/` y artifact `notification` | `notification/README.md` l.20, l.27, l.37; `notification/pom.xml` (`<artifactId>notification</artifactId>`) | FALLO |
| 2.12 | El plugin `.opencode/plugins/movies.ts` consulta la tabla **`pelicula`** (`titulo`, `anio_estreno`, `duracion_minutos`, `genero_id`) y el contrato del frontend (`frontend/README.md` l.40–51) usa el mismo esquema; el microservicio `movie` persiste la tabla **`movies`** (`title`, `release_year`, `genre`, `rating`, `description`, …). **Ninguna entidad del proyecto define `pelicula`** | `movies.ts` l.49; `frontend/README.md` l.40–51; `MovieEntity.java` (`@Table(name="movies")` + columnas) | FALLO |
| 2.13 | Puertos de `docker-compose.yaml` y de los `application.yml` coinciden en todos los servicios declarados (eureka 8761, gateway 8080→8090 host, kafka 8081→8082 host, frontend 3001) y todos se exponen solo a `127.0.0.1` | `docker-compose.yaml` l.27, l.46, l.88, l.107, l.124, l.148, l.174; `application.yml` de cada servicio | OK |
| 2.14 | El proyecto raíz es un npm project (`name: "videoteca"`) con una única dependencia `mariadb ^3.5.4` y `node_modules/` (7 paquetes); **no hay ninguna fuente JS/TS en la raíz** que lo use. Su único consumidor es el plugin `movies.ts` (vía symlink `.opencode/node_modules/mariadb → ../node_modules/mariadb`) | `package.json` raíz; `ls node_modules/`; `ls -la .opencode/node_modules` | hecho medido |
| 2.15 | Imágenes fijadas con tag estable: `mariadb:11.8`, `phpmyadmin/phpmyadmin:5.2`, `apache/kafka:4.4.0`, `eclipse-temurin:25-jre`, `node:22-alpine` | `docker-compose.yaml` l.16, l.41, l.67; Dockerfiles de eureka/gateway/kafka/frontend | OK |
| 2.16 | Toolchain del host: **OpenJDK 25.0.5.0.3** (Ubuntu), `mvn` **no** instalado (builds vía wrapper 3.9.14), Node **v24.22.3**, npm **11.19.1** | `java -version`; `mvn -version` → `command not found`; `node --version`; `maven-wrapper.properties` | OK |
| 2.17 | **Docker no es accesible** desde el usuario actual (`permission denied … /var/run/docker.sock`): el estado de la stack en ejecución (contenedores, BD) **no ha podido medirse** | `docker ps` | SIN MEDIR |
| 2.18 | En los `target/` de los 6 servicios hay `classes/` compiladas y `maven-status/`, pero **ningún jar** empaquetado (kafka añade `test-classes/`) | `ls services/*/target` | hecho medido |

## 3. Secrets y variables sensibles

| # | Hecho | Prueba | Estado |
|---|-------|--------|--------|
| 3.1 | Contraseña **`videoteca_root_dev`** como valor por defecto en el compose | `docker-compose.yaml` l.21 | FALLO |
| 3.2 | Contraseña **`videoteca_dev`** como valor por defecto para el usuario de app y para phpMyAdmin | `docker-compose.yaml` l.24, l.51 | FALLO |
| 3.3 | `password: ${DB_PASSWORD:videoteca_dev}` como default en el perfil por defecto **y** en el perfil `h2` | `actor/…/application.yml` l.19 y l.53 | FALLO |
| 3.4 | Idem en `movie` | `movie/…/application.yml` l.22 y l.58 | FALLO |
| 3.5 | **Credenciales hardcoded en código de plugin**: `user: 'videoteca', password: 'videoteca_dev'` (localhost:3306, bd `videoteca`) | `.opencode/plugins/movies.ts` l.34–40 | FALLO |
| 3.6 | Las credenciales de desarrollo aparecen además **documentadas** en el README de movie (tabla `videoteca`/`videoteca_dev`) | `movie/README.md` l.55–56 | FALLO |
| 3.7 | `notification` **no** tiene credenciales hardcoded: username/password de mail solo vía variables de entorno, sin default | `notification/…/application.yml` l.9–11; `notification/README.md` l.45, l.51–52 | OK |
| 3.8 | `eureka`, `gateway` y `kafka` no contienen credenciales en sus `application.yml` (solo URLs internas de red, sin secretos) | lectura de los 3 `application.yml` | OK |
| 3.9 | No existe ningún `.env` en el proyecto; solo `frontend/.env.example`, que contiene únicamente `NUXT_GATEWAY_URL` (no un secret) | `find . -name "*.env*"` → 1 resultado; `frontend/.env.example` | OK |
| 3.10 | Sin secretos en `.idea/` ni en código Java `main` (0 apariciones de `videoteca_dev`/`videoteca_root_dev` en `*.java`) | `grep -rniE "token\|password\|secret" .idea/` → 0; `grep -rn "videoteca_dev" --include=*.java` (excl. tests) → 0 | OK |
| 3.11 | Inventario completo de archivos que contienen `videoteca_dev`: `docker-compose.yaml`, `actor/…/application.yml`, `movie/…/application.yml`, `movie/README.md`, `.opencode/plugins/movies.ts` | `grep -rl "videoteca_dev" .` (excl. `node_modules`/`target`) | OK (medido) |
| 3.12 | Exposición en un remoto/registro: **no evaluable** porque no hay commits ni remoto (ver 1.2–1.4) | `git log`, `git remote -v` | SIN MEDIR |

## 4. Cobertura de testing

| # | Hecho | Prueba | Estado |
|---|-------|--------|--------|
| 4.1 | **Ninguno** de los 6 `pom.xml` declara JaCoCo ni ninguna otra herramienta de cobertura | `grep -ril jacoco services --include=pom.xml` → 0 resultados | FALLO |
| 4.2 | No existe **ningún** informe de cobertura en disco (ni en `target/`) | `find services -path '*jacoco*' -o -path '*coverage*'` → 0 resultados | FALLO |
| 4.3 | **Cobertura de línea/clase/rama: no medible** con los artefactos existentes (sin tool configurado, sin reportes). No se han ejecutado tests para medirla, ya que `./mvnw test` genera archivos en `target/` (regla de solo lectura) | 4.1 + 4.2 + regla 1 del encargo | **SIN MEDIR** |
| 4.4 | Inventario real de tests — `actor`: 3 clases (`ActorServiceTest`, `ActorIntegrationTest`, `ActorsServiceApplicationTests`), 25 `@Test` | `find services/actor/src/test -name '*.java'`; `grep -rh @Test` | OK (medido) |
| 4.5 | `movie`: 3 clases (`MovieServiceTest`, `MovieIntegrationTest`, `MoviesServiceApplicationTests`), 27 `@Test` | idem en `movie` | OK (medido) |
| 4.6 | `kafka`: 1 clase (`KafkaServiceApplicationTests`, `@SpringBootTest`), 1 `@Test` | idem en `kafka` | OK (medido) |
| 4.7 | `notification`: 5 clases (2 unitarios de repositorio, 2 unitarios de servicio, 1 integración `NotificationsApiIntegrationTest`), 82 `@Test` | idem en `notification` | OK (medido) |
| 4.8 | `eureka` y `gateway`: **0 clases de test** (el `spring-boot-starter-test` está declarado en ambos poms pero sin uso) | `find services/{eureka,gateway}/src/test -name '*.java'` → 0; poms | FALLO |
| 4.9 | `frontend`: **0 archivos de test** y **no existe script `test`** en `package.json` | `find services/frontend -name '*.test.*' -o -name '*.spec.*'` → 0; `frontend/package.json` l.9–15 | FALLO |
| 4.10 | Infraestructura de tests declarada: `actor`+`movie` usan H2 (`scope=test`) + `spring-boot-resttestclient`/`restclient`; `notification` usa `spring-boot-starter-webmvc-test` | poms de `actor`, `movie`, `notification` | OK (medido) |
| 4.11 | Si los tests actuales **pasan o fallan**: no evaluado (no se han ejecutado por la regla de solo lectura) | — | **SIN MEDIR** |

## Resumen ejecutivo (solo hechos medidos)

- **Repositorio:** un único repo (`/home/alumne`) con 0 commits y 0 archivos versionados → **FALLO** en versionado efectivo.
- **Coherencia:** 8 discrepancias medidas (puerto 8081 compartido por 3 servicios, ruta `/api/movies` inexistente en gateway, path `/api/v1/movies` vs `/api/movies`, 3 README desactualizados, esquema `pelicula` vs `movies`, dos versiones de Boot, `actor`/`movie`/`notification` fuera del stack Docker, plugin con esquema inexistente).
- **Secrets:** contraseña de desarrollo `videoteca_dev` presente en 5 ficheros (incl. código de plugin y README); root password en compose. `notification`, `eureka`, `gateway`, `kafka` y `frontend` limpios.
- **Cobertura:** **SIN MEDIR** en todos los servicios (sin tool de cobertura ni reportes); tests existen solo en `actor` (25), `movie` (27), `kafka` (1) y `notification` (82); `eureka`, `gateway` y `frontend` carecen de tests.
