package com.godavariskitchen.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "loyalty_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoyaltyProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // CUSTOMER
    // ==========================================

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            unique = true
    )
    private User user;

    // ==========================================
    // LOYALTY POINTS
    // ==========================================

    @Column(nullable = false)
    @Builder.Default
    private Long totalPoints = 0L;

    @Column(nullable = false)
    @Builder.Default
    private Long availablePoints = 0L;

    @Column(nullable = false)
    @Builder.Default
    private Long redeemedPoints = 0L;

    // ==========================================
    // DINING REWARD POINTS
    // ==========================================

    // Tracks dining earnings already included
    // in the customer's total loyalty points.
    // Prevents duplicate points during reconciliation.

    @Column(name = "dining_earned_points")
    private Long diningEarnedPoints;

    // ==========================================
    // LOYALTY TIER
    // ==========================================

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String tier = "BRONZE";

    // ==========================================
    // STATUS
    // ==========================================

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    // ==========================================
    // AUDIT DETAILS
    // ==========================================

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;
}