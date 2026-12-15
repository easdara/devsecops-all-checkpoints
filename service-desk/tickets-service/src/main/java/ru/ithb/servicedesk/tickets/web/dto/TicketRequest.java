package ru.ithb.servicedesk.tickets.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.ithb.servicedesk.tickets.domain.TicketPriority;

public record TicketRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotNull TicketPriority priority,
        @NotNull Long createdBy,
        Long assigneeId
) {
}
