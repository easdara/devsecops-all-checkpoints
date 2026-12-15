package ru.ithb.servicedesk.tickets.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.ithb.servicedesk.tickets.client.NotificationClient;
import ru.ithb.servicedesk.tickets.client.UserClient;
import ru.ithb.servicedesk.tickets.domain.Ticket;
import ru.ithb.servicedesk.tickets.domain.TicketPriority;
import ru.ithb.servicedesk.tickets.domain.TicketRepository;
import ru.ithb.servicedesk.tickets.domain.TicketStatus;
import ru.ithb.servicedesk.tickets.error.NotFoundException;
import ru.ithb.servicedesk.tickets.web.dto.TicketRequest;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository repository;

    @Mock
    private UserClient userClient;

    @Mock
    private NotificationClient notificationClient;

    @InjectMocks
    private TicketService service;

    @Test
    void createsTicketAndSendsNotification() {
        when(userClient.getUser(1L))
                .thenReturn(new UserClient.UserDto(1L, "ivanov", "Иван Иванов"));
        when(repository.save(any(Ticket.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(new TicketRequest(
                "Принтер не работает", "Не печатает документы", TicketPriority.HIGH, 1L, null));

        assertEquals(TicketStatus.NEW, result.status());
        assertEquals("Принтер не работает", result.title());
        verify(notificationClient).sendTicketEvent(any(), eq("TICKET_CREATED"), contains("Принтер"));
    }

    @Test
    void rejectsTicketForUnknownUser() {
        when(userClient.getUser(99L)).thenThrow(new NotFoundException("User 99 not found"));

        assertThrows(NotFoundException.class, () -> service.create(new TicketRequest(
                "Заявка", "Описание", TicketPriority.LOW, 99L, null)));

        verify(repository, never()).save(any());
    }

    @Test
    void changesStatus() {
        Ticket ticket = new Ticket("Заявка", "Описание", TicketStatus.NEW,
                TicketPriority.LOW, 1L, null, Instant.now());
        when(repository.findById(5L)).thenReturn(Optional.of(ticket));
        when(repository.save(any(Ticket.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.changeStatus(5L, TicketStatus.DONE);

        assertEquals(TicketStatus.DONE, result.status());
        verify(notificationClient).sendTicketEvent(isNull(), eq("TICKET_STATUS_CHANGED"), anyString());
    }

    @Test
    void failsWhenTicketIsMissing() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.findById(404L));
    }
}
