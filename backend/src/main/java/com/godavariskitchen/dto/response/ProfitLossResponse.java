package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfitLossResponse {
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal grossRevenue;
    private BigDecimal gstCollected;
    private BigDecimal refundsIssued;
    private BigDecimal netSalesRevenue;
    private BigDecimal totalOperationalExpenses;
    private BigDecimal netProfitOrLoss;
    private String status;
    private double netProfitMarginPercentage;
}