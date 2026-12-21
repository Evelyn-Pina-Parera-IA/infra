package cat.politecnicllevant.videoteca.dto;

import java.util.List;

/**
 * Cuerpo de error 400: {@code {"error": "Bad Request", "errors": [{"field": ..., "message": ...}]}}.
 */
public record ApiErrorResponseDto(String error, List<ApiErrorDetailDto> errors) {

}
