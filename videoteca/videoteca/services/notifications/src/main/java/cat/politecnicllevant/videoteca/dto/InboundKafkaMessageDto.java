package cat.politecnicllevant.videoteca.dto;

import java.util.Map;

/**
 * Mensaje entrante recibido por Kafka y convertido a notificación inbound.
 *
 * <p>Los mensajes publicados en el topic {@code videoteca-events} por el
 * microservicio de mensajería (u otros productores) se esperan como payload
 * JSON con esta forma. Se deserializan con Jackson y se delegan al
 * {@link cat.politecnicllevant.videoteca.service.InboundNotificationService}
 * para su persistencia.</p>
 *
 * @param sender       servicio/origen de la notificación
 * @param type         tipo de notificación (p. ej. MOVIE_ADDED, MOVIE_REMOVED)
 * @param subject      asunto/suma de la notificación
 * @param body         contenido
 * @param referenceId  referencia al recurso de origen (opcional)
 * @param payload      datos extra en JSON (opcional)
 */
public record InboundKafkaMessageDto(
        String sender,
        String type,
        String subject,
        String body,
        String referenceId,
        Map<String, Object> payload) {
}
