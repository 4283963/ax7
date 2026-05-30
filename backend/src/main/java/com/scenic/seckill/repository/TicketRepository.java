package com.scenic.seckill.repository;

import com.scenic.seckill.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByIdCardAndSaleDateAndStatus(String idCard, LocalDateTime saleDate, Ticket.TicketStatus status);

    long countBySaleDate(LocalDateTime saleDate);

    List<Ticket> findBySaleDateAndStatus(LocalDateTime saleDate, Ticket.TicketStatus status);
}
