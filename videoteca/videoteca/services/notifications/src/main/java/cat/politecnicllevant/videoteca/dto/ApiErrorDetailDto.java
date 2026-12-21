package cat.politecnicllevant.videoteca.dto;

/**
 * Detalle de un error de validación: campo y mensaje.
 */
public record ApiErrorDetailDto(String field, String message) {

}
