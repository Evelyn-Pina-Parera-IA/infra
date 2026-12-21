package cat.politecnicllevant.videoteca.actor.domain;

/**
 * Se lanza cuando un actor no existe en la base de datos.
 * Se traduce a HTTP 404 en {@link cat.politecnicllevant.videoteca.actor.controller.GlobalExceptionHandler}.
 */
public class ActorNotFoundException extends RuntimeException {

    public ActorNotFoundException(String message) {
        super(message);
    }
}
