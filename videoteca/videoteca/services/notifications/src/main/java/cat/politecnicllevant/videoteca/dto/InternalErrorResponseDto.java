package cat.politecnicllevant.videoteca.dto;

/**
 * Cuerpo de error 500 genérico de seguridad: mensaje fijo, sin stacktrace ni
 * detalles internos en el JSON.
 */
public record InternalErrorResponseDto(String error, String message) {

}
