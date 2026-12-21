package cat.politecnicllevant.videoteca.dto;

/**
 * Cuerpo de error 409: {@code {"error": "Conflict", "message": ..., "path": ...}}.
 */
public record ConflictErrorResponseDto(String error, String message, String path) {

}
