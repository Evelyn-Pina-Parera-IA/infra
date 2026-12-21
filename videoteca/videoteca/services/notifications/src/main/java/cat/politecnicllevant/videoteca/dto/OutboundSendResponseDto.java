package cat.politecnicllevant.videoteca.dto;

import cat.politecnicllevant.videoteca.domain.NotificationStatus;
import cat.politecnicllevant.videoteca.domain.OutboundNotification;

import java.time.Instant;
import java.util.UUID;

/**
 * Respuesta de {@code POST /outbound/send}: resumen del estado del envío.
 */
public record OutboundSendResponseDto(
		UUID id,
		NotificationStatus status,
		String to,
		String type,
		Instant sentAt,
		String errorMessage) {

	public static OutboundSendResponseDto from(OutboundNotification notification) {
		return new OutboundSendResponseDto(notification.id(), notification.status(), notification.to(),
				notification.type(), notification.sentAt(), notification.errorMessage());
	}

}
