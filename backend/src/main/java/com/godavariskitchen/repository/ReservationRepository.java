
package com.godavariskitchen.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.Reservation;
import com.godavariskitchen.enums.ReservationStatus;

@Repository
public interface ReservationRepository
        extends JpaRepository<Reservation, Long> {

    // ==========================================
    // CUSTOMER RESERVATIONS
    // ==========================================

    List<Reservation> findByStatusAndReservationDateAfter(ReservationStatus status, LocalDateTime date);

    List<Reservation> findByCustomerId(Long customerId);

    // ==========================================
    // RESERVATION HISTORY
    // ==========================================

    List<Reservation> findByCustomerIdOrderByReservationDateDesc(
            Long customerId);

    Optional<Reservation> findByIdAndCustomerId(
            Long reservationId,
            Long customerId);

    // ==========================================
    // RESERVATION COUNTS
    // ==========================================

    long countByCustomerId(Long customerId);

    long countByCustomerIdAndStatus(
            Long customerId,
            ReservationStatus status);

    // ==========================================
    // UPCOMING RESERVATIONS
    // ==========================================

    long countByCustomerIdAndReservationDateAfter(
            Long customerId,
            LocalDateTime dateTime);

    // ==========================================
    // UPCOMING ACTIVE RESERVATIONS
    // ==========================================

    long countByCustomerIdAndReservationDateAfterAndStatusIn(
            Long customerId,
            LocalDateTime dateTime,
            List<ReservationStatus> statuses);

    // ==========================================
    // RECENT RESERVATIONS
    // ==========================================

    List<Reservation> findTop5ByCustomerIdOrderByCreatedAtDesc(
            Long customerId);

    // ==========================================
    // WHATSAPP RESERVATION REMINDERS
    // Feature #252
    // ==========================================

    List<Reservation>
    findByReservationDateBetweenAndReminderSentFalseAndStatusNotIn(
            LocalDateTime startDate,
            LocalDateTime endDate,
            List<ReservationStatus> excludedStatuses);
}
