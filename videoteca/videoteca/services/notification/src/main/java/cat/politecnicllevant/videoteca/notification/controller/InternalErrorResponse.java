package cat.politecnicllevant.videoteca.notification.controller;

/**
 * Cuerpo de error 500 genérico de seguridad: mensaje fijo, sin stacktrace ni
 * detalles internos en el JSON.
 */
public record InternalErrorResponse(String error, String message) {

}
