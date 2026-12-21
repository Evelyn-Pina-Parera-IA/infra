package cat.politecnicllevant.videoteca.event;

import java.time.Instant;

/**
 * Evento publicado en el topic Kafka {@code videoteca-events} cuando se añade
 * una nueva película al catálogo.
 *
 * @param tipo        tipo de evento, siempre {@code PELICULA_AÑADIDA}
 * @param peliculaId  identificador de la película insertada
 * @param titulo      título de la película
 * @param anio        año de estreno
 * @param fechaAlta   instante en que se introdujo la película
 */
public record MovieAddedEvent(
        String tipo,
        Long peliculaId,
        String titulo,
        Integer anio,
        Instant fechaAlta
) {
}
