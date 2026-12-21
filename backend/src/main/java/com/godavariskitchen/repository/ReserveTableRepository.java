package com.godavariskitchen.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.ReserveTable;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.enums.TableType;

@Repository
public interface ReserveTableRepository extends JpaRepository<ReserveTable, Long> {

    // ==========================================
    // BASE CUSTOMER INQUIRIES
    // ==========================================

    java.util.Optional<ReserveTable> findByCustomerReservationId(Long customerReservationId);

    List<ReserveTable> findByCustomerId(Long customerId);

    // FEATURE #92: Chronological Customer Reservation History (Most recent first)
    List<ReserveTable> findByCustomerIdOrderByReservationDateDesc(Long customerId);

    List<ReserveTable> findByCustomerIdOrderByReservationDateDescReservationTimeDesc(Long customerId);

    List<ReserveTable> findByCustomerIdAndStatusOrderByReservationDateDesc(Long customerId, ReservationStatus status);

    // ==========================================
    // DATE & STATUS INQUIRIES
    // ==========================================

    List<ReserveTable> findByReservationDate(LocalDate reservationDate);

    List<ReserveTable> findByStatus(ReservationStatus status);

    List<ReserveTable> findByReservationDateAndStatus(LocalDate reservationDate, ReservationStatus status);

    List<ReserveTable> findByTableType(TableType tableType);

    List<ReserveTable> findByTableId(Long tableId);

    // ==========================================
    // ENTERPRISE CONFLICT CHECKS
    // ==========================================

    // Enterprise Check: Find overlapping reservations on a specific table within a time buffer
    @Query("SELECT r FROM ReserveTable r WHERE r.tableId = :tableId " +
           "AND r.reservationDate = :resDate " +
           "AND r.status IN ('CONFIRMED', 'PENDING') " +
           "AND r.reservationTime BETWEEN :startTime AND :endTime")
    List<ReserveTable> findConflictingReservations(
            @Param("tableId") Long tableId,
            @Param("resDate") LocalDate resDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime);

    // ==========================================
    // FEATURE #88: RESERVATION CALENDAR QUERIES
    // ==========================================

    // Fetch all bookings between start and end date ordered by date and time
    List<ReserveTable> findByReservationDateBetweenOrderByReservationDateAscReservationTimeAsc(
            LocalDate startDate,
            LocalDate endDate);

    // Fetch by customer and date range (for customer calendar view)
    List<ReserveTable> findByCustomerIdAndReservationDateBetweenOrderByReservationDateAscReservationTimeAsc(
            Long customerId,
            LocalDate startDate,
            LocalDate endDate);

    // ==========================================
    // FEATURE #95: RESERVATION REMINDER QUERIES
    // ==========================================

    // Scans for active confirmed dining bookings within a specific date & time operational window
    @Query("SELECT r FROM ReserveTable r WHERE r.reservationDate = :resDate " +
           "AND r.status = :status " +
           "AND r.reservationTime BETWEEN :startTime AND :endTime " +
           "ORDER BY r.reservationTime ASC")
    List<ReserveTable> findUpcomingConfirmedReservations(
            @Param("resDate") LocalDate resDate,
            @Param("status") ReservationStatus status,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime);
}