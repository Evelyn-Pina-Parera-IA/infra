package cat.politecnicllevant.videoteca.movie.controller;

import cat.politecnicllevant.videoteca.movie.dto.MovieRequestDto;
import cat.politecnicllevant.videoteca.movie.dto.MovieResponseDto;
import cat.politecnicllevant.videoteca.movie.service.MovieService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * API REST de películas.
 *
 * <p>El controller solo traduce HTTP ↔ llamadas al {@link MovieService};
 * las reglas viven en la capa de servicio.
 */
@RestController
@RequestMapping("/api/v1/movies")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    /**
     * Lista todas las películas.
     *
     * @param search búsqueda opcional por título (case-insensitive)
     */
    @GetMapping
    public List<MovieResponseDto> findAll(@RequestParam(name = "search", required = false) String search) {
        return movieService.findAll(search);
    }

    /** Detalle de una película por id. */
    @GetMapping("/{id}")
    public MovieResponseDto findById(@PathVariable Long id) {
        return movieService.findById(id);
    }

    /** Crea una película (201 + cabecera Location). */
    @PostMapping
    public ResponseEntity<MovieResponseDto> create(@Valid @RequestBody MovieRequestDto request) {
        MovieResponseDto created = movieService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** Sustitución completa de una película (200). */
    @PutMapping("/{id}")
    public MovieResponseDto update(@PathVariable Long id,
                                @Valid @RequestBody MovieRequestDto request) {
        return movieService.update(id, request);
    }

    /** Elimina una película (204). */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        movieService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
