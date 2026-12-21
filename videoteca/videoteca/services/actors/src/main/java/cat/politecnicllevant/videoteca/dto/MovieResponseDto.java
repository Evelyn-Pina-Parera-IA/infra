package cat.politecnicllevant.videoteca.dto;

import cat.politecnicllevant.videoteca.domain.Movie;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Datos de salida: respuesta de la API para una pelicula.
 */
public record MovieResponseDto(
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

    public static MovieResponseDto from(Movie movie) {
        return new MovieResponseDto(
                movie.id(),
                movie.title(),
                movie.description(),
                movie.releaseYear(),
                movie.durationMinutes(),
                movie.genre(),
                movie.posterUrl(),
                movie.createdAt(),
                movie.updatedAt());
    }
}
