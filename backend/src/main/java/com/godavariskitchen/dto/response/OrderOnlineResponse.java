package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.godavariskitchen.entity.OrderOnlineStatus;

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
public class OrderOnlineResponse {

    // ==========================================
    // ORDER ID
    // ==========================================

    private Long id;

    // ==========================================
    // CUSTOMER
    // ==========================================

    private Long customerId;

    // ==========================================
    // MENU ITEM
    // ==========================================

    private Long menuItemId;

    // ==========================================
    // QUANTITY
    // ==========================================

    private Integer quantity;

    // ==========================================
    // TOTAL AMOUNT
    // ==========================================

    private BigDecimal totalAmount;

    // ==========================================
    // ORDER STATUS
    // ==========================================

    private OrderOnlineStatus status;

    // ==========================================
    // DELIVERY ADDRESS
    // ==========================================

    private String deliveryAddress;

    // ==========================================
    // SPECIAL INSTRUCTIONS
    // ==========================================

    private String specialInstructions;

    // ==========================================
    // TIMESTAMPS
    // ==========================================

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}