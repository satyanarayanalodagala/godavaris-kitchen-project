package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PendingOrdersResponse {
    private long totalPendingOrders;
    private long activeKitchenTickets;
    private Map<String, Long> statusBreakdown;
    private List<PendingOrderSummary> oldestPendingOrders;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PendingOrderSummary {
        private Long orderId;
        private String orderNumber;
        private String status;
        private BigDecimal totalAmount;
        private LocalDateTime orderDate;
    }
}