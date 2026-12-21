package cat.politecnicllevant.videoteca.domain;

import cat.politecnicllevant.videoteca.entity.MovieEntity;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modelo de dominio de una pelicula: representa la pelicula en memoria,
 * desvinculada de la entidad de persistencia.
 */
public record Movie(
        UUID id,
        String title,
        String description,
        Integer releaseYear,
        Integer durationMinutes,
        String genre,
        String posterUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    /**
     * Construye el dominio a partir de la entidad de persistencia.
     */
    public static Movie from(MovieEntity entity) {
        return new Movie(
                entity.getId(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getReleaseYear(),
                entity.getDurationMinutes(),
                entity.getGenre(),
                entity.getPosterUrl(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
