package cat.politecnicllevant.videoteca.dto;

/**
 * Cuerpo de error 404: {@code {"error": "Not Found", "message": ..., "path": ...}}.
 */
public record NotFoundErrorResponseDto(String error, String message, String path) {

}
