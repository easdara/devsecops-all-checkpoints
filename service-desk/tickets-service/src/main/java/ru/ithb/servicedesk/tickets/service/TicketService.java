package ru.ithb.servicedesk.tickets.service;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.ithb.servicedesk.tickets.client.NotificationClient;
import ru.ithb.servicedesk.tickets.client.UserClient;
import ru.ithb.servicedesk.tickets.domain.Ticket;
import ru.ithb.servicedesk.tickets.domain.TicketPriority;
import ru.ithb.servicedesk.tickets.domain.TicketRepository;
import ru.ithb.servicedesk.tickets.domain.TicketStatus;
import ru.ithb.servicedesk.tickets.error.NotFoundException;
import ru.ithb.servicedesk.tickets.web.dto.TicketRequest;
import ru.ithb.servicedesk.tickets.web.dto.TicketResponse;

import java.time.Instant;
import java.util.List;

@Service
public class TicketService {

    private final TicketRepository repository;
    private final UserClient userClient;
    private final NotificationClient notificationClient;

    public TicketService(TicketRepository repository,
                         UserClient userClient,
                         NotificationClient notificationClient) {
        this.repository = repository;
        this.userClient = userClient;
        this.notificationClient = notificationClient;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "tickets", key = "#status == null ? 'ALL' : #status.name()")
    public List<TicketResponse> findAll(TicketStatus status) {
        List<Ticket> tickets = status == null
                ? repository.findAllByOrderByIdAsc()
                : repository.findByStatusOrderByIdAsc(status);
        return tickets.stream().map(TicketResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse findById(Long id) {
        return TicketResponse.from(getTicket(id));
    }

    @Transactional
    @CacheEvict(cacheNames = "tickets", allEntries = true)
    public TicketResponse create(TicketRequest request) {
        userClient.getUser(request.createdBy());
        if (request.assigneeId() != null) {
            userClient.getUser(request.assigneeId());
        }

        Ticket ticket = new Ticket(
                request.title().trim(),
                request.description().trim(),
                TicketStatus.NEW,
                request.priority() == null ? TicketPriority.MEDIUM : request.priority(),
                request.createdBy(),
                request.assigneeId(),
                Instant.now()
        );
        Ticket saved = repository.save(ticket);
        notificationClient.sendTicketEvent(
                saved.getId(),
                "TICKET_CREATED",
                "Создана заявка #" + saved.getId() + ": " + saved.getTitle()
        );
        return TicketResponse.from(saved);
    }

    @Transactional
    @CacheEvict(cacheNames = "tickets", allEntries = true)
    public TicketResponse update(Long id, TicketRequest request) {
        Ticket ticket = getTicket(id);
        userClient.getUser(request.createdBy());
        if (request.assigneeId() != null) {
            userClient.getUser(request.assigneeId());
        }

        ticket.setTitle(request.title().trim());
        ticket.setDescription(request.description().trim());
        ticket.setPriority(request.priority() == null ? ticket.getPriority() : request.priority());
        ticket.setAssigneeId(request.assigneeId());
        ticket.setUpdatedAt(Instant.now());

        Ticket saved = repository.save(ticket);
        notificationClient.sendTicketEvent(
                saved.getId(),
                "TICKET_UPDATED",
                "Обновлена заявка #" + saved.getId() + ": " + saved.getTitle()
        );
        return TicketResponse.from(saved);
    }

    @Transactional
    @CacheEvict(cacheNames = "tickets", allEntries = true)
    public TicketResponse changeStatus(Long id, TicketStatus status) {
        Ticket ticket = getTicket(id);
        ticket.setStatus(status);
        ticket.setUpdatedAt(Instant.now());

        Ticket saved = repository.save(ticket);
        notificationClient.sendTicketEvent(
                saved.getId(),
                "TICKET_STATUS_CHANGED",
                "Заявка #" + saved.getId() + " переведена в статус " + status
        );
        return TicketResponse.from(saved);
    }

    @Transactional
    @CacheEvict(cacheNames = "tickets", allEntries = true)
    public void delete(Long id) {
        Ticket ticket = getTicket(id);
        repository.delete(ticket);
        notificationClient.sendTicketEvent(
                id,
                "TICKET_DELETED",
                "Удалена заявка #" + id + ": " + ticket.getTitle()
        );
    }

    private Ticket getTicket(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Ticket " + id + " not found"));
    }
}
