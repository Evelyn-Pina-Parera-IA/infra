package cat.politecnicllevant.videoteca.event;

import java.time.Instant;

/**
 * Evento recibido por Kafka del topic {@code videoteca-events} cuando se añade
 * una nueva película al catálogo (publicado por el microservicio {@code movies}).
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
