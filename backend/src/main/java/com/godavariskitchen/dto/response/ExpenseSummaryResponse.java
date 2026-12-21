package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.godavariskitchen.entity.DailyExpense;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseSummaryResponse {
    private LocalDate startDate;
    private LocalDate endDate;
    private int expenseCount;
    private BigDecimal totalExpenseAmount;
    private Map<String, BigDecimal> categoryBreakdown;
    private List<DailyExpense> expenses;
}