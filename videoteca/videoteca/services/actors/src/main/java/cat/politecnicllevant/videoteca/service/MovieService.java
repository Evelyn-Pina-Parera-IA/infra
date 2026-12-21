package cat.politecnicllevant.videoteca.service;

import cat.politecnicllevant.videoteca.domain.Movie;
import cat.politecnicllevant.videoteca.domain.MovieNotFoundException;
import cat.politecnicllevant.videoteca.dto.MovieDto;
import cat.politecnicllevant.videoteca.entity.MovieEntity;
import cat.politecnicllevant.videoteca.repository.MovieRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Reglas de negocio del CRUD de peliculas.
 *
 * <p>Capa intermedia entre el {@code MovieController} (solo HTTP) y el
 * {@code repository} (persistencia).
 */
@Service
public class MovieService {

    private final MovieRepository repository;

    public MovieService(MovieRepository repository) {
        this.repository = repository;
    }

    /**
     * Lista peliculas con paginacion. Si se indica {@code title}, filtra por
     * coincidencia parcial de titulo (sin distinguir mayusculas).
     */
    @Transactional(readOnly = true)
    public Page<Movie> findAll(String title, Pageable pageable) {
        Page<MovieEntity> page = (title == null || title.isBlank())
                ? repository.findAll(pageable)
                : repository.findByTitleContainingIgnoreCase(title.trim(), pageable);
        return page.map(Movie::from);
    }

    /**
     * Devuelve la pelicula con el id indicado o lanza {@link MovieNotFoundException}.
     */
    @Transactional(readOnly = true)
    public Movie findById(UUID id) {
        return repository.findById(id)
                .map(Movie::from)
                .orElseThrow(() -> notFound(id));
    }

    /**
     * Crea una nueva pelicula y devuelve el dominio ya persistido (con id y fechas).
     */
    @Transactional
    public Movie create(MovieDto dto) {
        return Movie.from(repository.save(MovieEntity.from(dto)));
    }

    /**
     * Actualizacion completa de la pelicula indicada: los campos no enviados
     * (null) se vacian.
     */
    @Transactional
    public Movie update(UUID id, MovieDto dto) {
        MovieEntity entity = repository.findById(id).orElseThrow(() -> notFound(id));
        entity.updateFrom(dto);
        // Se fija explícitamente para que la respuesta 200 refleje la modificación
        // real; @PreUpdate queda como red de seguridad.
        entity.setUpdatedAt(LocalDateTime.now());
        // Se persiste por dirty-checking al finalizar la transacción.
        return Movie.from(entity);
    }

    /**
     * Elimina la pelicula indicada.
     */
    @Transactional
    public void delete(UUID id) {
        if (!repository.existsById(id)) {
            throw notFound(id);
        }
        repository.deleteById(id);
    }

    private MovieNotFoundException notFound(UUID id) {
        return new MovieNotFoundException(id);
    }
}
