package ru.ithb.servicedesk.tickets.web.dto;

import jakarta.validation.constraints.NotNull;
import ru.ithb.servicedesk.tickets.domain.TicketStatus;

public record StatusRequest(@NotNull TicketStatus status) {
}
