package ru.ithb.servicedesk.notifications.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.ithb.servicedesk.notifications.domain.Notification;
import ru.ithb.servicedesk.notifications.domain.NotificationRepository;
import ru.ithb.servicedesk.notifications.web.dto.NotificationRequest;
import ru.ithb.servicedesk.notifications.web.dto.NotificationResponse;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public NotificationResponse create(NotificationRequest request) {
        Notification notification = new Notification(
                request.ticketId(),
                request.event().trim(),
                request.message().trim(),
                Instant.now()
        );
        Notification saved = repository.save(notification);
        log.info("NOTIFICATION ticket={} event={} message={}",
                saved.getTicketId(), saved.getEvent(), saved.getMessage());
        return NotificationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> findAll(Long ticketId) {
        List<Notification> notifications = ticketId == null
                ? repository.findAllByOrderByIdDesc()
                : repository.findByTicketIdOrderByIdDesc(ticketId);
        return notifications.stream().map(NotificationResponse::from).toList();
    }
}
