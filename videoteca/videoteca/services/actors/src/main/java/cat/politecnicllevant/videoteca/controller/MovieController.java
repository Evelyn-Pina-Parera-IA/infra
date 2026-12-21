package cat.politecnicllevant.videoteca.controller;

import cat.politecnicllevant.videoteca.dto.MovieDto;
import cat.politecnicllevant.videoteca.dto.MovieResponseDto;
import cat.politecnicllevant.videoteca.service.MovieService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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
import java.util.UUID;

/**
 * API REST de peliculas (CRUD).
 *
 * <p>El controller solo traduce HTTP ↔ llamadas al {@link MovieService};
 * las reglas viven en la capa de servicio. Un id de path con formato
 * inválido (no UUID) se traduce a 400 por la {@link GlobalExceptionHandler}.
 */
@RestController
@RequestMapping("/api/v1/movies")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    /**
     * Lista peliculas con paginacion (200). Opcional: {@code ?title=...}
     * (coincidencia parcial, sin distinguir mayusculas).
     */
    @GetMapping
    public Page<MovieResponseDto> list(
            @RequestParam(required = false) String title,
            @PageableDefault(size = 20, sort = "title", direction = Sort.Direction.ASC) Pageable pageable) {
        return movieService.findAll(title, pageable).map(MovieResponseDto::from);
    }

    /** Detalle de una pelicula por id (200 / 404). */
    @GetMapping("/{id}")
    public MovieResponseDto findById(@PathVariable UUID id) {
        return MovieResponseDto.from(movieService.findById(id));
    }

    /**
     * Crea una pelicula (201 + cabecera Location absoluta, p. ej.
     * {@code http://host:8081/api/v1/movies/{id}}). 400 si el cuerpo no es válido.
     */
    @PostMapping
    public ResponseEntity<MovieResponseDto> create(@Valid @RequestBody MovieDto movieDto) {
        MovieResponseDto created = MovieResponseDto.from(movieService.create(movieDto));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** Actualizacion completa de una pelicula (200). 404 si no existe, 400 si el cuerpo no es válido. */
    @PutMapping("/{id}")
    public MovieResponseDto update(@PathVariable UUID id, @Valid @RequestBody MovieDto movieDto) {
        return MovieResponseDto.from(movieService.update(id, movieDto));
    }

    /** Elimina una pelicula (204). 404 si no existe. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        movieService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
