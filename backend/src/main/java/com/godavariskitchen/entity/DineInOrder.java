package com.godavariskitchen.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.godavariskitchen.enums.DineInOrderStatus;
import com.godavariskitchen.enums.PaymentStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "dine_in_orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DineInOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String orderNumber;

    @Column
    private Long customerId;

    @Column
    private Long reservationId;

    @Column
    private Long tableId;

    @Column(length = 30)
    private String tableNumber;

    // ==========================================
    // ORDER TYPE AND STATUS
    // ==========================================

    @Column(nullable = false)
    @Builder.Default
    private Boolean preOrder = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    @Builder.Default
    private DineInOrderStatus status = DineInOrderStatus.PLACED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    // ==========================================
    // BILLING AND GST
    // ==========================================

    @Column(nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal subtotalAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal cgstAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal sgstAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal grandTotalAmount = BigDecimal.ZERO;

    // ==========================================
    // ADVANCE PAYMENT AND REMAINING BALANCE
    // ==========================================

    @Column(nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal advancePaidAmount = BigDecimal.ZERO;

    // Stores the required advance calculated at food booking.
    // Nullable for compatibility with existing records.
    @Column(precision = 10, scale = 2)
    private BigDecimal requiredAdvanceAmount;

    @Column(nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal remainingBalanceAmount = BigDecimal.ZERO;

    @Column(length = 30)
    private String paymentMethod;

    // ==========================================
    // FOOD PREPARATION AND SPECIAL INSTRUCTIONS
    // ==========================================

    @Column(length = 500)
    private String specialInstructions;

    @Column
    private Integer estimatedPrepMinutes;

    @Column
    private LocalDateTime readyAt;

    @Column
    private LocalDateTime servedAt;

    // ==========================================
    // CUSTOMER FEEDBACK
    // ==========================================

    @Column
    private Integer foodRating;

    @Column
    private Integer serviceRating;

    @Column(length = 1000)
    private String feedbackComment;

    // ==========================================
    // ORDER ITEMS
    // ==========================================

    @OneToMany(
            mappedBy = "dineInOrder",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER
    )
    @Builder.Default
    private List<DineInOrderItem> items = new ArrayList<>();

    // ==========================================
    // AUDIT FIELDS
    // ==========================================

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // ==========================================
    // RELATIONSHIP HELPER
    // ==========================================

    public void addItem(DineInOrderItem item) {
        items.add(item);
        item.setDineInOrder(this);
    }

    // ==========================================
    // ENTITY LIFECYCLE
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

        if (preOrder == null) {
            preOrder = false;
        }

        if (status == null) {
            status = DineInOrderStatus.PLACED;
        }

        if (paymentStatus == null) {
            paymentStatus = PaymentStatus.UNPAID;
        }

        if (subtotalAmount == null) {
            subtotalAmount = BigDecimal.ZERO;
        }

        if (cgstAmount == null) {
            cgstAmount = BigDecimal.ZERO;
        }

        if (sgstAmount == null) {
            sgstAmount = BigDecimal.ZERO;
        }

        if (grandTotalAmount == null) {
            grandTotalAmount = BigDecimal.ZERO;
        }

        if (advancePaidAmount == null) {
            advancePaidAmount = BigDecimal.ZERO;
        }

        if (remainingBalanceAmount == null) {
            remainingBalanceAmount = BigDecimal.ZERO;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}