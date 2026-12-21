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
public class CartResponse {

    private Long cartId;

    private Long userId;

    private List<CartItemResponse> items;

    private Integer totalItems;

    private BigDecimal subtotal;

    private String couponCode;

    private BigDecimal discountAmount;

    // Feature #77 - Tax Calculation (GST)
    private BigDecimal taxRate;
    private BigDecimal cgst;
    private BigDecimal sgst;
    private BigDecimal taxAmount;

    // Feature #78 - Delivery Charge
    private BigDecimal deliveryCharge;

    // Feature #80 - Special Instructions
    private String cookingInstructions;
    private String deliveryInstructions;

    private BigDecimal finalAmount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}