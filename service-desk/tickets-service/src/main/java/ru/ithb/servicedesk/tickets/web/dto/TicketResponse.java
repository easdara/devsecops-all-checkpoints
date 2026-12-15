package ru.ithb.servicedesk.tickets.web.dto;

import ru.ithb.servicedesk.tickets.domain.Ticket;
import ru.ithb.servicedesk.tickets.domain.TicketPriority;
import ru.ithb.servicedesk.tickets.domain.TicketStatus;

import java.io.Serializable;
import java.time.Instant;

public record TicketResponse(
        Long id,
        String title,
        String description,
        TicketStatus status,
        TicketPriority priority,
        Long createdBy,
        Long assigneeId,
        Instant createdAt,
        Instant updatedAt
) implements Serializable {

    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getCreatedBy(),
                ticket.getAssigneeId(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }
}
