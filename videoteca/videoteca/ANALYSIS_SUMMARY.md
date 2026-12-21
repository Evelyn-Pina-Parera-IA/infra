# Videoteca Microservices Architecture Analysis

## 1. Overall Project Structure

The project is a microservices architecture built with **Spring Boot 4** (Java 25) and consists of the following services:

```
videoteca/
├── docker-compose.yaml    # Orchestrates all services (MariaDB, Kafka, Eureka, Gateway, Frontend)
├── package.json           # Root dependencies
├── services/
│   ├── actors/           # Actors microservice (Java Maven)
│   ├── eureka/           # Service registration/discovery (Spring Cloud Netflix Eureka Server)
│   ├── frontend/         # Nuxt 3 frontend application
│   ├── gateway/          # API Gateway (Spring Cloud Gateway / WebFlux)
│   ├── kafka/            # Kafka event messaging microservice
│   ├── movies/           # Movies microservice (Java Maven)
│   └── notifications/    # Notification service (in-memory repos + Kafka)
└── .gitignore
```

## 2. Movies Microservice Organization

**Location**: `services/movies/`

### Core Components:
- **`MovieController.java`** - REST controller at `/api/v1/movies`
  - `GET /` - List all movies (with optional search filter)
  - `GET /{id}` - Get movie by ID
  - `POST /` - Create new movie
  - `PUT /{id}` - Update movie
  - `DELETE /{id}` - Delete movie
  - `GET /actors` - **List all actors** (delegates to actors microservice)
  - `GET /actors/{id}` - **Get actor by ID** (delegates to actors microservice)

- **`MovieService.java`** - Service layer with business logic
  - `findAll(String search)` - Query movies
  - `findById(Long id)` - Get movie by ID
  - `create(MovieRequestDto)` - Create new movie
  - `update(Long id, MovieRequestDto)` - Update movie
  - `delete(Long id)` - Delete movie
  - `findAllActors()` - **Calls actors microservice via RestTemplate + Eureka**

- **`MovieRepository.java`** - Spring Data JPA repository for `MovieEntity`

- **`MovieEntity.java`** - JPA entity mapped to `movies` table
  - Fields: id, title, director, release_year, genre, description, rating, created_at, updated_at

- **DTOs**:
  - `MovieRequestDto` - Input validation with Jakarta Bean Validation
  - `MovieResponseDto` - Output format with `fromEntity()` converter

- **`ActorService.java`** - **Key service that connects to actors microservice**
  - Uses `RestTemplate` to call `http://actors/api/v1/actors` (Eureka service discovery)
  - `findAllActors()` - Returns list of `ActorResponseDto`
  - `findActorById(UUID id)` - Returns single actor or throws exception

### Package Structure:
```
cat.politecnicllevant.videoteca.movies
├── controller/MovieController.java
├── service/MovieService.java
├── service/ActorService.java        <-- Cross-microservice dependency
├── repository/MovieRepository.java
├── entity/MovieEntity.java
├── dto/MovieRequestDto.java
├── dto/MovieResponseDto.java
├── dto/ActorResponseDto.java
├── util/JpaConfig.java
└── domain/MovieNoEncontradaException.java
```

### Port: 8082 (defined in `application.yml`)

## 3. Actors Microservice Organization

**Location**: `services/actors/`

### Core Components:
- **`ActorController.java`** - REST controller at `/api/v1/actors`
  - Standard CRUD operations for actors

- **`ActorService.java`** - Service layer with business logic
  - `findAll()` - List all actors
  - `findById(UUID id)` - Get actor by ID
  - `create(ActorRequestDto)` - Create new actor
  - `update(UUID id, ActorRequestDto)` - Update actor
  - `patch(UUID id, ActorPatchRequestDto)` - Partial update

- **`ActorRepository.java`** - Spring Data JPA repository for `ActorEntity`

- **`ActorEntity.java`** - JPA entity mapped to `actors` table
  - Uses `@ElementCollection` for filmography (embedded `FilmographyEntryEntity`)
  - UUID-based generated ID
  - Virtual threads enabled in configuration

- **`MovieService.java`** - Movie domain service (different from movies microservice's MovieService)
  - Handles Movie domain objects (`cat.politecnicllevant.videoteca.domain.Movie`)
  - Not to be confused with `movies` microservice's `MovieService`

- **DTOs**:
  - `ActorRequestDto`, `ActorResponseDto`, `ActorPatchRequestDto`
  - `MovieDto`, `MovieResponseDto`
  - `FilmographyEntryRequestDto`, `FilmographyEntryResponseDto`

### Package Structure:
```
cat.politecnicllevant.videoteca.actors
├── controller/ActorController.java
├── service/ActorService.java
├── repository/ActorRepository.java
├── entity/ActorEntity.java
├── entity/FilmographyEntryEntity.java
├── dto/ActorRequestDto.java
├── dto/ActorResponseDto.java
├── dto/ActorPatchRequestDto.java
├── dto/MovieDto.java
├── dto/MovieResponseDto.java
├── dto/FilmographyEntryRequestDto.java
├── dto/FilmographyEntryResponseDto.java
├── domain/ActorNotFoundException.java
├── domain/MovieNotFoundException.java
└── util/JpaConfig.java
```

### Port: 8081 (defined in `application.yml`)

## 4. Connection Between Movies and Actors Microservices

### **Explicit Connection Pattern:**

The movies microservice **directly connects** to the actors microservice using Spring's `RestTemplate` with Eureka service discovery.

**Key Evidence**:

1. **`movies/src/main/java/.../service/ActorService.java`**:
   ```java
   @Service
   public class ActorService {
       private final RestTemplate restTemplate;
       // ...
       public List<ActorResponseDto> findAllActors() {
           String url = "http://actors/api/v1/actors"; // Eureka resolves "actors" service name
           ResponseEntity<List> response = restTemplate.getForEntity(url, List.class);
       }
   }
   ```

2. **`movies/src/main/java/.../service/MovieService.java`**:
   ```java
   @Service
   public class MovieService {
       private final RestTemplate restTemplate;
       // ...
       @Transactional(readOnly = true)
       public List<ActorResponseDto> findAllActors() {
           String url = "http://actors/api/v1/actors";
           ResponseEntity<List<ActorResponseDto>> response = restTemplate.exchange(
                   url, HttpMethod.GET, null,
                   new ParameterizedTypeReference<List<ActorResponseDto>>() {}
           );
           return response.getBody();
       }
   }
   ```

3. **`movies/src/main/java/.../controller/MovieController.java`**:
   ```java
   @RestController
   @RequestMapping("/api/v1/movies")
   public class MovieController {
       private final ActorService actorService; // Injected
       // ...
       @GetMapping("/actors")
       public List<ActorResponseDto> findAllActors() {
           return actorService.findAllActors(); // Delegates to service
       }
       
       @GetMapping("/actors/{id}")
       public ActorResponseDto findActorById(@PathVariable UUID id) {
           return actorService.findActorById(id);
       }
   }
   ```

### **Eureka Service Discovery**:
- All services register with the Eureka server (`services/eureka`) on port 8761
- Services communicate using logical service names (e.g., `http://actors/...`) instead of hardcoded host:port
- The `http://actors/api/v1/actors` URL resolves via Eureka service registry at runtime

### **Data Model Consistency**:
- The actors microservice owns the `actors` table and actor data
- The movies microservice **reads** actor data via REST API but does not persist it
- Actor DTOs in the movies service are mapped from the response of the actors microservice
- The actors microservice has its own `MovieEntity` and `MovieRepository` for managing movie-actor relationships independently

## 5. Inter-Microservice Communication Patterns

### **A. Eureka Service Discovery (Primary)**
- **Server**: `services/eureka` on port 8761
- **Client**: All other microservices register and discover each other via Eureka
- **Configuration**: Spring Cloud `2025.1.4` train (Oakwood)
- **Usage**: Services call each other using `http://<service-name>/...` URLs

### **B. REST over HTTP (Secondary)**
- **Movies → Actors**: `RestTemplate.getForEntity()` or `restTemplate.exchange()`
- **Gateway → Services**: Spring Cloud Gateway routes to service names
- **Pattern**: Synchronous HTTP calls with `RestTemplate`

### **C. Apache Kafka (Event Messaging)**
- **Service**: `services/kafka` on port 8081
- **Producer**: `MessageProducerService.send(payload)` - publishes to `kafka.topic.events`
- **Consumer**: `MessageConsumerService.onMessage()` - listens to `${kafka.topic.events}`
- **Usage**: Event-driven communication, not used for core movies/actors CRUD

### **D. API Gateway (Entry Point)**
- **Service**: `services/gateway` 
- **Role**: Spring Cloud Gateway entry point, routes requests to appropriate microservices
- **Port**: 8080 (exposed as 8090 on host via Docker)
- **Dependencies**: Registers with Eureka, has Eureka client dependency
- **Frontend**: Nuxt 3 frontend communicates exclusively through the gateway

### **E. Database Sharing**
- **Primary**: MariaDB (docker-compose) is the shared database
- **Movies**: Owns `movies` table via `MovieEntity`
- **Actors**: Owns `actors` table via `ActorEntity` + `actor_filmography` junction table
- **Pattern**: Each service owns its own data (bounded context), no direct DB sharing

### **F. Docker Networking**
- Services communicate via Docker service names (e.g., `mariadb`, `kafka-broker`, `eureka`, `gateway`, `actors`, `movies`)
- Environment variables configure connections (DB host, port, credentials)

## 6. Directory Structure Summary

### Movies Service:
```
services/movies/
├── pom.xml                              # Maven config, Spring Boot 4 + Spring Cloud 2025.1.4
├── src/main/java/...
│   └── cat/politecnicllevant/videoteca/movies/
│       ├── controller/MovieController.java
│       ├── service/MovieService.java
│       ├── service/ActorService.java      ← Key: actors connection
│       ├── repository/MovieRepository.java
│       ├── entity/MovieEntity.java
│       ├── dto/MovieRequestDto.java
│       ├── dto/MovieResponseDto.java
│       ├── dto/ActorResponseDto.java
│       ├── util/JpaConfig.java
│       ├── domain/MovieNoEncontradaException.java
│       └── MoviesServiceApplication.java
│── src/main/resources/application.yml   # Port 8082, MariaDB config
│── src/test/...                         # Integration tests
│── target/                              # Build output
└── README.md
```

### Actors Service:
```
services/actors/
├── pom.xml                              # Maven config, Spring Boot 4
├── src/main/java/...
│   └── cat/politecnicllevant/videoteca/actors/
│       ├── controller/ActorController.java
│       ├── service/ActorService.java
│       ├── repository/ActorRepository.java
│       ├── entity/ActorEntity.java
│       ├── entity/FilmographyEntryEntity.java
│       ├── dto/ActorRequestDto.java
│       ├── dto/ActorResponseDto.java
│       ├── dto/ActorPatchRequestDto.java
│       ├── dto/MovieDto.java
│       ├── dto/MovieResponseDto.java
│       ├── dto/FilmographyEntryRequestDto.java
│       ├── dto/FilmographyEntryResponseDto.java
│       ├── domain/ActorNotFoundException.java
│       ├── domain/MovieNotFoundException.java
│       └── ActorsServiceApplication.java
│── src/main/resources/application.yml   # Port 8081, MariaDB config
│── src/test/...                         # Integration tests
│── target/                              # Build output
│── README.md
```

## Key Takeaways

1. **Direct HTTP Communication**: Movies ↔ Actors connection is via `RestTemplate` + Eureka service discovery
2. **Service Names**: `http://actors/api/v1/actors` - the `actors` name is resolved by Eureka
3. **Ownership**: Each microservice owns its data; movies service reads actor data but doesn't persist it
4. **Architecture Pattern**: Spring Cloud microservices with Eureka service discovery, REST over HTTP for synchronous calls, Kafka for events
5. **Gateway**: API gateway is the entry point; frontend never talks directly to microservices
6. **Technology Stack**: Spring Boot 4, Java 25, Spring Cloud 2025.1.4, Maven, MariaDB, Apache Kafka, Nuxt 3