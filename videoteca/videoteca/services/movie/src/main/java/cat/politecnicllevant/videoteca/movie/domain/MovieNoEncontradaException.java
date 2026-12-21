package cat.politecnicllevant.videoteca.movie.domain;

/**
 * Se lanza cuando una película no existe en la base de datos.
 * Se traduce a HTTP 404 en {@link cat.politecnicllevant.videoteca.movie.controller.GlobalExceptionHandler}.
 */
public class MovieNoEncontradaException extends RuntimeException {

    public MovieNoEncontradaException(String message) {
        super(message);
    }
}
