package ru.ithb.servicedesk.tickets.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotificationClient {

    private static final Logger log = LoggerFactory.getLogger(NotificationClient.class);

    private final RestClient restClient;

    public NotificationClient(RestClient.Builder builder,
                              @Value("${clients.notifications-service.url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    /**
     * Уведомления не должны ломать основной сценарий: если сервис недоступен,
     * заявка всё равно сохраняется, а ошибка пишется в лог.
     */
    public void sendTicketEvent(Long ticketId, String event, String message) {
        try {
            restClient.post()
                    .uri("/api/notifications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new NotificationRequest(ticketId, event, message))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Could not send notification for ticket {}: {}", ticketId, ex.getMessage());
        }
    }

    public record NotificationRequest(Long ticketId, String event, String message) {
    }
}
