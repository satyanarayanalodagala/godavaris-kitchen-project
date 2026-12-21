package com.godavariskitchen.dto.response;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KitchenEfficiencyResponse {
    private long totalKitchenTickets;
    private long completedOrReadyTickets;
    private long slaBreachedTickets;
    private double slaCompliancePercentage;
    private double averageEstimatedPrepMinutes;
    private double averageActualPrepMinutes;
    private Map<String, Long> stationWiseTicketDistribution;
}