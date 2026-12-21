package com.godavariskitchen.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.godavariskitchen.enums.ExpenseCategory;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DailyExpenseRequest {

    @NotBlank(message = "Expense title is required")
    private String title;

    @NotNull(message = "Expense category is required")
    private ExpenseCategory category;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amount;

    private LocalDate expenseDate;
    private String paymentMode;
    private String notes;
}