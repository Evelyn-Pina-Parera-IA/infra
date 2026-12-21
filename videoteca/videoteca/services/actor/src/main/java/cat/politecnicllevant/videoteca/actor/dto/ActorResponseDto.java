package cat.politecnicllevant.videoteca.actor.dto;

import cat.politecnicllevant.videoteca.actor.entity.ActorEntity;
import cat.politecnicllevant.videoteca.actor.entity.FilmographyEntryEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * DTO de salida para exponer un actor en la API.
 */
public record ActorResponseDto(
        UUID id,
        String name,
        LocalDate birthDate,
        String birthPlace,
        String biography,
        List<FilmographyEntryResponseDto> filmography,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static ActorResponseDto fromEntity(ActorEntity actor) {
        List<FilmographyEntryResponseDto> filmography = actor.getFilmography() == null
                ? List.of()
                : actor.getFilmography().stream()
                        .map(FilmographyEntryResponseDto::fromEntity)
                        .toList();
        return new ActorResponseDto(
                actor.getId(),
                actor.getName(),
                actor.getBirthDate(),
                actor.getBirthPlace(),
                actor.getBiography(),
                filmography,
                actor.getCreatedAt(),
                actor.getUpdatedAt()
        );
    }
}
