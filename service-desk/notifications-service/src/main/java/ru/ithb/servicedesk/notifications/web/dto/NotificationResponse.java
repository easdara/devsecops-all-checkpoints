package ru.ithb.servicedesk.notifications.web.dto;

import ru.ithb.servicedesk.notifications.domain.Notification;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        Long ticketId,
        String event,
        String message,
        Instant createdAt
) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getTicketId(),
                notification.getEvent(),
                notification.getMessage(),
                notification.getCreatedAt()
        );
    }
}
