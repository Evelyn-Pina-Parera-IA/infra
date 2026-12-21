package cat.politecnicllevant.videoteca.notification.dto;

import cat.politecnicllevant.videoteca.notification.domain.NotificationStatus;
import cat.politecnicllevant.videoteca.notification.domain.OutboundNotification;

import java.time.Instant;
import java.util.UUID;

/**
 * Resumen de una notificación saliente para listados.
 */
public record OutboundSummaryDto(
		UUID id,
		String to,
		String subject,
		String type,
		NotificationStatus status,
		Instant createdAt,
		Instant sentAt) {

	public static OutboundSummaryDto from(OutboundNotification notification) {
		return new OutboundSummaryDto(notification.id(), notification.to(), notification.subject(),
				notification.type(), notification.status(), notification.createdAt(), notification.sentAt());
	}

}
