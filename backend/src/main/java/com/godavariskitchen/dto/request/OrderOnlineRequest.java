package com.godavariskitchen.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderOnlineRequest {

    // ==========================================
    // CUSTOMER
    // ==========================================

    @NotNull(message = "Customer ID is required")
    private Long customerId;

    // ==========================================
    // MENU ITEM
    // ==========================================

    @NotNull(message = "Menu item ID is required")
    private Long menuItemId;

    // ==========================================
    // QUANTITY
    // ==========================================

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    // ==========================================
    // TOTAL AMOUNT
    // ==========================================

    @NotNull(message = "Total amount is required")
    @DecimalMin(value = "0.01", message = "Total amount must be greater than 0")
    private BigDecimal totalAmount;

    // ==========================================
    // DELIVERY ADDRESS
    // ==========================================

    @NotBlank(message = "Delivery address is required")
    @Size(max = 500, message = "Delivery address cannot exceed 500 characters")
    private String deliveryAddress;

    // ==========================================
    // SPECIAL INSTRUCTIONS
    // ==========================================

    @Size(max = 500, message = "Special instructions cannot exceed 500 characters")
    private String specialInstructions;
}