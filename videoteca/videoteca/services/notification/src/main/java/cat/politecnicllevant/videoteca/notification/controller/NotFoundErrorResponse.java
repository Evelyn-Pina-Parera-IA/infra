package cat.politecnicllevant.videoteca.notification.controller;

/**
 * Cuerpo de error 404: {@code {"error": "Not Found", "message": ..., "path": ...}}.
 */
public record NotFoundErrorResponse(String error, String message, String path) {

}
