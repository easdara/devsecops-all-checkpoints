package ru.ithb.servicedesk.notifications.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.ithb.servicedesk.notifications.domain.Notification;
import ru.ithb.servicedesk.notifications.domain.NotificationRepository;
import ru.ithb.servicedesk.notifications.web.dto.NotificationRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository repository;

    @InjectMocks
    private NotificationService service;

    @Test
    void storesNotification() {
        when(repository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(new NotificationRequest(7L, "TICKET_CREATED", "Создана заявка #7"));

        assertEquals(7L, result.ticketId());
        assertEquals("TICKET_CREATED", result.event());
        assertNotNull(result.createdAt());
        verify(repository).save(any(Notification.class));
    }
}
