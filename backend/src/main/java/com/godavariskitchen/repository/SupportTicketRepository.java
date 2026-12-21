package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.SupportTicket;
import com.godavariskitchen.enums.TicketCategory;
import com.godavariskitchen.enums.TicketPriority;
import com.godavariskitchen.enums.TicketStatus;

@Repository
public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    // Existing methods (preserved)
    List<SupportTicket> findAllByOrderByCreatedAtDesc();

    List<SupportTicket> findByStatusOrderByCreatedAtDesc(TicketStatus status);

    long countByStatus(TicketStatus status);

    // Module 14: Ticket Lookup & Customer History (#218, #224)
    Optional<SupportTicket> findByTicketNumber(String ticketNumber);

    List<SupportTicket> findByCustomerEmailOrderByCreatedAtDesc(String customerEmail);

    List<SupportTicket> findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(String customerEmail);

    // Module 14: Category, Priority & Staff Filtering (#219, #220, #221)
    List<SupportTicket> findByCategoryOrderByCreatedAtDesc(TicketCategory category);

    List<SupportTicket> findByPriorityOrderByCreatedAtDesc(TicketPriority priority);

    List<SupportTicket> findByAssignedToIgnoreCaseOrderByCreatedAtDesc(String assignedTo);

    @Query("""
            SELECT t FROM SupportTicket t
            WHERE (:status IS NULL OR t.status = :status)
              AND (:category IS NULL OR t.category = :category)
              AND (:priority IS NULL OR t.priority = :priority)
            ORDER BY t.createdAt DESC
            """)
    List<SupportTicket> findFilteredTickets(
            @Param("status") TicketStatus status,
            @Param("category") TicketCategory category,
            @Param("priority") TicketPriority priority
    );

    // Module 14: Dashboard & Analytics Aggregations (#217, #229, #231)
    long countByCategory(TicketCategory category);

    long countByPriority(TicketPriority priority);

    long countByAssignedToIsNull();

    long countBySatisfactionRatingIsNotNull();

    @Query("SELECT AVG(t.satisfactionRating) FROM SupportTicket t WHERE t.satisfactionRating IS NOT NULL")
    Double findAverageSatisfactionRating();
}