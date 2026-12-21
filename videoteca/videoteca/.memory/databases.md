
# Databases — Videoteca

> Última revisión: 2026-12-01. **Regla: nunca almacenar credenciales ni secretos aquí** (ver `AGENTS.,md`).

## Instancia de base de datos

| Dato | Valor |
|------|-------|
| Motor | MariaDB `11.8` (imagen oficial) |
| Contenedor | `videoteca_mariadb` |
| BD del proyecto | `videoteca` (creada vía `MARIADB_DATABASE`) |
| Puerto host | `127.0.0.1:3306` (solo local) |
| Volumen | `mariadb_data` → `/var/lib/mysql` (persistente) |
| Gestión web | phpMyAdmin en `127.0.0.1:8080` (contenedor `videoteca_phpmyadmin`) |

### Credenciales (SOLO nombres de variables — ver valor en `docker-compose.yaml`)

- Usuario root: variable `MARIADB_ROOT_PASSWORD` (valor por defecto solo para desarrollo).
- Usuario de aplicación: variables `MARIADB_USER` / `MARIADB_PASSWORD` (defaults de desarrollo).
- Los microservicios las leen con `DB_USER` / `DB_PASSWORD` (defaults coincidentes con el compose).
- **No fijar valores reales en este archivo ni en ningún archivo versionado.** En producción externalizar vía `.env` o secret manager.

## Esquema gestionado por JPA (Hibernate `ddl-auto`)

> 2026-12-01: `movies` usa `ddl-auto: none` (mapea tablas de siembra, ver abajo); solo `actors` sigue en `update`.

### Tabla legacy `movies` — **ya no mapeada** por ninguna entidad

| Columna | Tipo | Nulos | Notas |
|---------|------|-------|-------|
| `id` | bigint auto_increment | NO | PK |
| `title` | varchar(300) | NO | |
| `director` | varchar(200) | YES | |
| `release_year` | int | NO | |
| `genre` | varchar(100) | YES | |
| `description` | varchar(2000) | YES | |
| `rating` | decimal(3,2) | YES | |
| `created_at` / `updated_at` | datetime(6) | NO | |

- Era la tabla del microservicio `movies` (entidad `Movie` anterior, 1 fila "El Padrino"). Desde 2026-12-01 la entidad `Movie` mapea `pelicula`; esta tabla queda **huérfana en la BD** (no se ha eliminado a propósito).

### Tabla `actors` — microservicio `actors` (entidad `Actor`)

| Columna | Tipo | Nulos | Notas |
|---------|------|-------|-------|
| `id` | uuid | NO | PK (UUID) |
| `name` | varchar(120) | NO | |
| `birth_date` | date | YES | |
| `birth_place` | varchar(120) | YES | |
| `biography` | varchar(1000) | YES | |
| `created_at` / `updated_at` | datetime(6) | NO | |

### Tabla `actor_filmography` — coleccion `filmography` de `Actor` (`FilmographyEntry`)

| Columna | Tipo | Nulos | Notas |
|---------|------|-------|-------|
| `actor_id` | uuid | NO | FK → `actors.id` (PK compuesta con title implícita) |
| `title` | varchar(200) | NO | |
| `role` | varchar(120) | YES | |
| `film_year` | int | YES | |

- `Actor.filmography` es `@OneToMany` bidireccional sobre `FilmographyEntry` (tablas `actors` + `actor_filmography`).
- Las tablas JPA usan nombres en **minúsculas** (`movies`, `actors`, `actor_filmography`). En Linux MariaDB los nombres de tabla son sensibles a mayúsculas: consultar siempre en minúsculas.

## Tablas de siembra (Sakila) — mapeadas desde 2026-12-01 por `movies`

Estas tablas ya existían en la BD `videoteca` como datos de ejemplo tipo *Sakila*. Desde 2026-12-01 **`pelicula` y `genero` están mapeadas** por el microservicio `movies` (entidades `Movie` y `Genero`), con `ddl-auto: none`: Hibernate no hace DDL sobre ellas; el esquema lo gestiona el siembra `resources/mariadb/videoteca-simple.sql`.

| Tabla | Filas (2026-12-01) | Descripción |
|-------|--------------------|-------------|
| `pelicula` | 1000 | `id smallint unsigned AI, titulo varchar(128), sinopsis text, anio_estreno year(4), duracion_minutos smallint unsigned, genero_id smallint unsigned NOT NULL (FK), director_id smallint unsigned (FK)` — mapeada por `Movie` |
| `genero` | 16 | `id smallint unsigned AI, nombre varchar(25) UNIQUE` — mapeada por `Genero` (solo para validar la FK `genero_id`) |
| `actor` | 200 | `id, nombre, apellidos, biografia, fecha_nacimiento, foto, nacionalidad` (p. ej. PENELOPE GUINESS) — no mapeada |
| `director` | 0 | `id, nombre, apellidos` — no mapeada (referenciada por `pelicula.director_id`) |
| `pelicula_actor` | — | tabla relacional `pelicula_id, actor_id` (PK compuesta) — no mapeada |

> Nota: la tabla `pelicula` es la que sirve la API `/api/v1/movies` y el frontend Nuxt. `director` y `pelicula_actor` siguen sin entidad (si se mapean, aplicar también `ddl-auto: none`).

## Perfiles de datos (tests)

- Perfiles `h2` en `movies` y `actors`: BD en memoria H2 `MODE=MariaDB`, `ddl-auto: create-drop`, **solo scope=test** (el driver H2 no está en el classpath de runtime; no sirve para arrancar la app empaquetada).
- `notifications`: sin BD persistente — stores en memoria (inbound/outbound) con eviction por `NOTIFICATIONS_STORE_MAX_SIZE` (default 10000).

## Conexión desde el host (sin credenciales hardcoded)

```bash
# Usuario de aplicación (valor de password en docker-compose.yaml / .env):
docker exec -it videoteca_mariadb /usr/bin/mariadb -u videoteca -p videoteca
# El binario en la imagen mariadb:11.8 es `mariadb` (no existe `mysql`).
```