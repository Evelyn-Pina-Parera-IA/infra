# Actors

Microservicio de la **videoteca** con la gestión de **actores** y **películas** (CRUD).

- **Java 25** + **Spring Boot 4.1.2** (Spring Framework 7, Jakarta EE 11, Jackson 3, Hibernate 7)
- Persistencia: **Spring Data JPA** sobre **MariaDB** (`videoteca`, stack local en [`../../docker-compose.yaml`](../../docker-compose.yaml))
- Validación: Jakarta Validation (cuerpos de petición validados con `@Valid`)
- Errores: **RFC 9457** (`ProblemDetail`, `Content-Type: application/problem+json`) con mensajes en español
- Ids: **UUID** generados por el servicio; fechas `createdAt`/`updatedAt` (`LocalDateTime`) mantenidas con callbacks JPA
- Tests: integración HTTP real con `TestRestTemplate` sobre H2 en memoria (modo MariaDB, perfil `h2`)

## Estructura

```
cat.politecnicllevant.videoteca
├── ActorsServiceApplication   punto de entrada
├── controller/
│   ├── ActorController        endpoints REST de actores
│   ├── MovieController        endpoints REST de películas
│   └── GlobalExceptionHandler errores uniformes (RFC 9457)
├── domain/
│   ├── ActorNotFoundException
│   ├── Movie                  modelo de dominio
│   └── MovieNotFoundException
├── service/
│   ├── ActorService           logica de negocio de actores
│   └── MovieService           logica de negocio de peliculas
├── repository/
│   ├── ActorRepository        Spring Data JPA
│   └── MovieRepository        Spring Data JPA
├── entity/
│   ├── ActorEntity            entidad JPA (tabla actors)
│   ├── FilmographyEntryEntity filmografía embebida del actor
│   └── MovieEntity            entidad JPA (tabla movies)
└── dto/
    ├── ActorRequestDto / ActorPatchRequestDto / ActorResponseDto
    ├── FilmographyEntryRequestDto / FilmographyEntryResponseDto
    ├── MovieDto               entrada (POST/PUT) con validacion
    └── MovieResponseDto       salida
```

## Endpoints

### Películas

| Método | Ruta                | Descripción                                        | Éxito | Errores |
|--------|---------------------|----------------------------------------------------|-------|---------|
| GET    | `/api/v1/movies`    | Lista paginada. Filtro opcional `?title=` (parcial) | 200   | —       |
| GET    | `/api/v1/movies/{id}`| Detalle de una película                           | 200   | 400, 404|
| POST   | `/api/v1/movies`    | Alta de película (201 + cabecera `Location`)       | 201   | 400     |
| PUT    | `/api/v1/movies/{id}`| Actualización completa                            | 200   | 400, 404|
| DELETE | `/api/v1/movies/{id}`| Baja de película                                  | 204   | 404     |

### Actores

| Método | Ruta                | Descripción                                  | Éxito | Errores |
|--------|---------------------|----------------------------------------------|-------|---------|
| GET    | `/api/v1/actors`    | Lista de actores                             | 200   | —       |
| GET    | `/api/v1/actors/{id}`| Detalle de un actor                          | 200   | 400, 404|
| POST   | `/api/v1/actors`    | Alta de actor (201 + cabecera `Location`)    | 201   | 400     |
| PUT    | `/api/v1/actors/{id}`| Sustitución completa                         | 200   | 400, 404|
| PATCH  | `/api/v1/actors/{id}`| Actualización parcial                        | 200   | 400, 404|
| DELETE | `/api/v1/actors/{id}`| Baja de actor                                | 204   | 404     |

### Ejemplos

```bash
# Alta de película
curl -X POST http://localhost:8081/api/v1/movies \
  -H "Content-Type: application/json" \
  -d '{"title":"The Matrix","description":"A hacker discovers the truth.","releaseYear":1999,"durationMinutes":136,"genre":"Sci-Fi","posterUrl":"https://example.com/matrix.jpg"}'

# Lista (paginada, ?title= filtra por parte del título)
curl "http://localhost:8081/api/v1/movies?title=ma&size=10&sort=title,asc"

# Detalle
curl http://localhost:8081/api/v1/movies/<id-uuid>

# Actualización
curl -X PUT http://localhost:8081/api/v1/movies/<id-uuid> \
  -H "Content-Type: application/json" \
  -d '{"title":"The Matrix (remastered)","releaseYear":1999,"durationMinutes":136,"genre":"Sci-Fi"}'

# Baja
curl -X DELETE http://localhost:8081/api/v1/movies/<id-uuid>
```

## Modelos de datos

**Película** — campo obligatorio para alta/actualización: `title` (no vacío, máx 255). El resto es opcional
(`description` máx 1024, `releaseYear` 1888-2100, `durationMinutes` 1-600, `genre` máx 100,
`posterUrl` URL `http(s)` válida, máx 500). En `PUT` el cuerpo reemplaza todos los campos (los omitidos pasan a null).

**Actor** — campo obligatorio: `name` (no vacío, máx 120). Opcionales: `birthDate` (fecha),
`birthPlace` (máx 120), `biography` (máx 1000) y `filmography` (lista de `{title, year, role}`).

## Errores

Todas las respuestas de error siguen **RFC 9457** (`application/problem+json`), con `status`,
`title`, `detail` y — en fallos de validación — un objeto `errors` con el mensaje por campo
(mensajes en español, p. ej. `"El título es obligatorio"`). Un id de path con formato no
UUID se traduce a 400; una ruta no mapeada, a 404.

## Arranque

Requisitos: JDK 25, Maven, stack local de la videoteca (`docker compose up -d` en la raíz del proyecto).

```bash
cd videoteca/services/actors
mvn spring-boot:run
```

La API queda en **http://localhost:8081** (el 8080 lo ocupa phpMyAdmin).
Con `ddl-auto: update`, Hibernate crea/actualiza las tablas `actors`, `actor_filmography` y `movies` en la BBDD `videoteca` al arrancar.

## Tests

No necesitan Docker: usan H2 en memoria en modo MariaDB (perfil `h2`; cada clase de test
emplea su propia URL de H2 vía `@DynamicPropertySource` para no compartir la BD en memoria).

```bash
mvn test
```
