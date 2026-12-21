package cat.politecnicllevant.videoteca.actor.dto;

import cat.politecnicllevant.videoteca.actor.entity.FilmographyEntryEntity;

/**
 * DTO de salida para una entrada de filmografía expuesta en la API.
 */
public record FilmographyEntryResponseDto(
        String title,
        Integer year,
        String role
) {

    public static FilmographyEntryResponseDto fromEntity(FilmographyEntryEntity entry) {
        return new FilmographyEntryResponseDto(entry.getTitle(), entry.getYear(), entry.getRole());
    }
}
