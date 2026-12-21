package com.godavariskitchen.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.enums.TableType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "reserve_tables")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReserveTable {

    // ==========================================
    // PRIMARY KEY
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // CUSTOMER
    // ==========================================

    @Column(nullable = false)
    private Long customerId;

    @Column(name = "customer_reservation_id", unique = true)
    private Long customerReservationId;

    // ==========================================
    // ALLOCATED PHYSICAL TABLE (OPTIONAL / NULLABLE UNTIL ASSIGNED)
    // ==========================================

    @Column(name = "table_id")
    private Long tableId;

    // ==========================================
    // PREFERRED TABLE TYPE
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(name = "table_type", length = 30)
    @Builder.Default
    private TableType tableType = TableType.STANDARD;

    // ==========================================
    // RESERVATION DATE
    // ==========================================

    @Column(nullable = false)
    private LocalDate reservationDate;

    // ==========================================
    // RESERVATION TIME
    // ==========================================

    @Column(nullable = false)
    private LocalTime reservationTime;

    // ==========================================
    // NUMBER OF GUESTS
    // ==========================================

    @Column(nullable = false)
    private Integer numberOfGuests;

    // ==========================================
    // RESERVATION STATUS
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ReservationStatus status = ReservationStatus.PENDING;

    // ==========================================
    // SPECIAL REQUEST
    // ==========================================

    @Column(length = 500)
    private String specialRequest;

    // ==========================================
    // CREATED AT
    // ==========================================

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    // ==========================================
    // UPDATED AT
    // ==========================================

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    // ==========================================
    // BEFORE INSERT
    // ==========================================

    @PrePersist
    protected void onCreate() {

        LocalDateTime now = LocalDateTime.now();

        if (createdAt == null) {
            createdAt = now;
        }

        if (updatedAt == null) {
            updatedAt = now;
        }

        if (status == null) {
            status = ReservationStatus.PENDING;
        }

        if (tableType == null) {
            tableType = TableType.STANDARD;
        }
    }

    // ==========================================
    // BEFORE UPDATE
    // ==========================================

    @PreUpdate
    protected void onUpdate() {

        updatedAt = LocalDateTime.now();
    }
}