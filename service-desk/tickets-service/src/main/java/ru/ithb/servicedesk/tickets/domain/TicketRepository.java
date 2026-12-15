package ru.ithb.servicedesk.tickets.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByStatusOrderByIdAsc(TicketStatus status);

    List<Ticket> findAllByOrderByIdAsc();
}
