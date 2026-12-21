package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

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
public class OrderSummaryResponse {

    // Customer Information
    private Long customerId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;

    // Cart Items
    private Long cartId;
    private List<CartItemResponse> items;
    private Integer totalItems;

    // Financial Breakdown
    private BigDecimal subtotal;
    private String couponCode;
    private BigDecimal discountAmount;
    private BigDecimal taxRate;
    private BigDecimal cgst;
    private BigDecimal sgst;
    private BigDecimal taxAmount;
    private BigDecimal deliveryCharge;
    private BigDecimal finalAmount;

    // Feature #80 - Special Instructions
    private String cookingInstructions;
    private String deliveryInstructions;

    // Delivery & Order Metadata
    private String estimatedDeliveryTime;
    private LocalDateTime generatedAt;
}