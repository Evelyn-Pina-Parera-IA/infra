package cat.politecnicllevant.videoteca.controller;

import cat.politecnicllevant.videoteca.dto.MovieCreateRequest;
import cat.politecnicllevant.videoteca.event.MovieAddedEvent;
import cat.politecnicllevant.videoteca.event.MovieEventProducer;
import cat.politecnicllevant.videoteca.repository.MovieRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
public class MovieController {

    private final MovieRepository movieRepository;
    private final MovieEventProducer eventProducer;

    public MovieController(MovieRepository movieRepository,
                           MovieEventProducer eventProducer) {
        this.movieRepository = movieRepository;
        this.eventProducer = eventProducer;
    }

    @GetMapping("/api/movies")
    public ResponseEntity<Map<String, String>> getMovies() {
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Películas endpoint"));
    }

    /**
     * Crea una nueva película y publica un evento {@link MovieAddedEvent} en
     * el topic Kafka {@code videoteca-events}.
     *
     * @param request datos de la película a crear
     * @return 201 con el identificador de la película creada
     */
    @PostMapping("/api/movies")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<Map<String, Object>> createMovie(@Valid @RequestBody MovieCreateRequest request) {
        Long id = movieRepository.save(request);

        MovieAddedEvent evento = new MovieAddedEvent(
                "PELICULA_AÑADIDA",
                id,
                request.titulo(),
                request.anioEstreno(),
                Instant.now()
        );
        eventProducer.sendMovieAdded(evento);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", id, "titulo", request.titulo(), "status", "creada"));
    }
}
