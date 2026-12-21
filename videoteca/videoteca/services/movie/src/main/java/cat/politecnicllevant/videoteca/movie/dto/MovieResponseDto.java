package cat.politecnicllevant.videoteca.movie.dto;

import cat.politecnicllevant.videoteca.movie.entity.MovieEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO de salida para exponer una película en la API.
 */
public record MovieResponseDto(
        Long id,
        String title,
        String director,
        Integer releaseYear,
        String genre,
        String description,
        BigDecimal rating,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static MovieResponseDto fromEntity(MovieEntity movie) {
        return new MovieResponseDto(
                movie.getId(),
                movie.getTitle(),
                movie.getDirector(),
                movie.getReleaseYear(),
                movie.getGenre(),
                movie.getDescription(),
                movie.getRating(),
                movie.getCreatedAt(),
                movie.getUpdatedAt()
        );
    }
}
