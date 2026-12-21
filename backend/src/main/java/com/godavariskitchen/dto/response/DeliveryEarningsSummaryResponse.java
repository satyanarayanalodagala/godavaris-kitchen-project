package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.util.List;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DeliveryEarningsSummaryResponse {
    private Long partnerId;
    private String partnerCode;
    private String partnerName;
    private String upiId;
    private String bankAccountMasked;
    private Integer totalCompletedDeliveries;
    private BigDecimal todayEarnings;
    private Integer todayDeliveriesCount;
    private BigDecimal totalBaseDeliveryFees;
    private BigDecimal totalSurgeBonuses;
    private BigDecimal totalCustomerTips;
    private BigDecimal lifetimeEarnings;
    private BigDecimal pendingPayoutBalance;
    private List<TripEarningBreakdown> recentTripEarnings;

    @Data
    @Builder
    public static class TripEarningBreakdown {
        private Long assignmentId;
        private String deliveryCode;
        private Long referenceOrderId;
        private BigDecimal baseFee;
        private BigDecimal surgeBonus;
        private BigDecimal tipAmount;
        private BigDecimal tripTotal;
        private String deliveredAt;
    }
}