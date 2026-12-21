package cat.politecnicllevant.videoteca.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos de entrada para crear o actualizar una pelicula (POST/PUT /api/v1/movies).
 * Los campos opcionales pueden llegar a ser null.
 */
public record MovieDto(

        @NotBlank(message = "El título es obligatorio")
        @Size(max = 255, message = "El título debe tener como máximo 255 caracteres")
        String title,

        @Size(max = 1024, message = "La descripción debe tener como máximo 1024 caracteres")
        String description,

        @Min(value = 1888, message = "El año de estreno debe ser 1888 o posterior")
        @Max(value = 2100, message = "El año de estreno no puede superar 2100")
        Integer releaseYear,

        @Min(value = 1, message = "La duración debe ser de al menos 1 minuto")
        @Max(value = 600, message = "La duración no puede superar 600 minutos")
        Integer durationMinutes,

        @Size(max = 100, message = "El género debe tener como máximo 100 caracteres")
        String genre,

        // BV 3.1 (Jakarta EE 11) no incluye @URL; se valida el esquema http(s) con @Pattern.
        @Pattern(regexp = "^https?://\\S+$", message = "La URL del póster debe ser una URL http(s) válida")
        @Size(max = 500, message = "La URL del póster debe tener como máximo 500 caracteres")
        String posterUrl
) {
}
