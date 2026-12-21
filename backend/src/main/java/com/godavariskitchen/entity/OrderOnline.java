package com.godavariskitchen.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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
@Table(name = "order_online")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderOnline {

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

    // ==========================================
    // MENU ITEM
    // ==========================================

    @Column(nullable = false)
    private Long menuItemId;

    // ==========================================
    // QUANTITY
    // ==========================================

    @Column(nullable = false)
    @Builder.Default
    private Integer quantity = 1;

    // ==========================================
    // TOTAL AMOUNT
    // ==========================================

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    // ==========================================
    // ORDER STATUS
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private OrderOnlineStatus status = OrderOnlineStatus.PENDING;

    // ==========================================
    // DELIVERY ADDRESS
    // ==========================================

    @Column(nullable = false, length = 500)
    private String deliveryAddress;

    // ==========================================
    // SPECIAL INSTRUCTIONS
    // ==========================================

    @Column(length = 500)
    private String specialInstructions;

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
            status = OrderOnlineStatus.PENDING;
        }

        if (quantity == null) {
            quantity = 1;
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