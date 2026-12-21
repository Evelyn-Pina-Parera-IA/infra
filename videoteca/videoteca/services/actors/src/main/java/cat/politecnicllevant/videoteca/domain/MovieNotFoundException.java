package cat.politecnicllevant.videoteca.domain;

import java.util.UUID;

/**
 * Se lanza cuando una pelicula no existe en la base de datos.
 * Se traduce a HTTP 404 en {@link cat.politecnicllevant.videoteca.controller.GlobalExceptionHandler}.
 */
public class MovieNotFoundException extends RuntimeException {

    public MovieNotFoundException(UUID id) {
        super("Pelicula con id %s no encontrada".formatted(id));
    }
}
