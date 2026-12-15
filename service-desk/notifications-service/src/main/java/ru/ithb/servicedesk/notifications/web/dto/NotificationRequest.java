package ru.ithb.servicedesk.notifications.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NotificationRequest(
        @NotNull Long ticketId,
        @NotBlank @Size(max = 64) String event,
        @NotBlank @Size(max = 500) String message
) {
}
