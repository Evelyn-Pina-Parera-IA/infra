package cat.politecnicllevant.videoteca.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Petición para crear una nueva película en el catálogo.
 *
 * @param titulo          título de la película (obligatorio)
 * @param sinopsis        sinopsis (opcional)
 * @param anioEstreno     año de estreno (obligatorio)
 * @param duracionMinutos duración en minutos (opcional)
 * @param generoId        identificador del género (opcional, FK a tabla genero)
 */
public record MovieCreateRequest(
        @NotBlank @Size(max = 128) String titulo,
        @Size(max = 1000) String sinopsis,
        @NotNull Integer anioEstreno,
        @Positive Integer duracionMinutos,
        Integer generoId
) {
}
