package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PeakHoursResponse {
    private String scope;
    private String peakHourSlot;
    private long peakHourOrderCount;
    private List<HourlySlot> hourlyDistribution;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HourlySlot {
        private int hour;
        private String timeSlot;
        private long orderCount;
        private BigDecimal revenue;
    }
}