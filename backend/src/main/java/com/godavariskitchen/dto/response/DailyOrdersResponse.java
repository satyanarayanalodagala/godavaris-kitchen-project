package com.godavariskitchen.dto.response;

import java.time.LocalDate;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyOrdersResponse {
    private LocalDate date;
    private long totalDailyOrders;
    private long completedOrders;
    private long inProgressOrders;
    private long cancelledOrders;
    private long kitchenTicketsGenerated;
    private Map<String, Long> statusBreakdown;
    private Map<String, Long> orderTypeBreakdown;
}