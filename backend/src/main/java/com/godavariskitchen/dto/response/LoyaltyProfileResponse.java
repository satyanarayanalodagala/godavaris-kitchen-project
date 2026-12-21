package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.godavariskitchen.entity.LoyaltyProfile;
import com.godavariskitchen.service.DiningLoyaltyPolicy;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LoyaltyProfileResponse {

    // ==========================================
    // PROFILE DETAILS
    // ==========================================

    private Long id;

    private Long customerId;

    private String customerName;

    // ==========================================
    // LOYALTY POINTS
    // ==========================================

    private Long totalPoints;

    private Long availablePoints;

    private Long redeemedPoints;

    private Long diningEarnedPoints;

    // ==========================================
    // REWARD POLICY
    // ==========================================

    private Integer rupeesPerDiningPoint;

    // ==========================================
    // MEMBERSHIP DETAILS
    // ==========================================

    private String tier;

    private Boolean active;

    // ==========================================
    // AUDIT DETAILS
    // ==========================================

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ==========================================
    // ENTITY TO RESPONSE MAPPING
    // ==========================================

    public static LoyaltyProfileResponse fromEntity(
            LoyaltyProfile loyaltyProfile) {

        return LoyaltyProfileResponse.builder()

                .id(loyaltyProfile.getId())

                .customerId(
                        loyaltyProfile.getUser().getId()
                )

                .customerName(
                        loyaltyProfile.getUser().getFirstName()
                                + " "
                                + loyaltyProfile.getUser().getLastName()
                )

                // ==========================================
                // LOYALTY POINTS
                // ==========================================

                .totalPoints(
                        loyaltyProfile.getTotalPoints()
                )

                .availablePoints(
                        loyaltyProfile.getAvailablePoints()
                )

                .redeemedPoints(
                        loyaltyProfile.getRedeemedPoints()
                )

                .diningEarnedPoints(
                        loyaltyProfile.getDiningEarnedPoints() == null
                                ? 0L
                                : loyaltyProfile.getDiningEarnedPoints()
                )

                // ==========================================
                // REWARD POLICY
                // ==========================================

                .rupeesPerDiningPoint(
                        DiningLoyaltyPolicy.RUPEES_PER_POINT
                )

                // ==========================================
                // MEMBERSHIP DETAILS
                // ==========================================

                .tier(
                        loyaltyProfile.getTier()
                )

                .active(
                        loyaltyProfile.getActive()
                )

                // ==========================================
                // AUDIT DETAILS
                // ==========================================

                .createdAt(
                        loyaltyProfile.getCreatedAt()
                )

                .updatedAt(
                        loyaltyProfile.getUpdatedAt()
                )

                .build();
    }
}