package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.enums.PaymentMethod;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.PaymentStatus;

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
public class OrderResponse {

    private Long orderId;
    private String orderNumber;
    private Long customerId;
    private String customerName;
    private String customerEmail;
    private String contactPhone;
    private String deliveryAddress;

    private List<OrderItemResponse> items;
    private Integer totalItems;

    // Financial Snapshot
    private BigDecimal subtotal;
    private String couponCode;
    private BigDecimal discountAmount;
    private BigDecimal taxRate;
    private BigDecimal cgst;
    private BigDecimal sgst;
    private BigDecimal taxAmount;
    private BigDecimal deliveryCharge;
    private BigDecimal totalAmount;

    // Flow 2 advance-payment snapshot returned immediately after checkout.
    private PaymentOrderType paymentOrderType;
    private PaymentStatus paymentStatus;
    private BigDecimal requiredAdvanceAmount;
    private BigDecimal advancePaidAmount;
    private BigDecimal remainingBalanceAmount;
    private BigDecimal balanceAfterAdvance;

    // Status & Instructions
    private OrderStatus status;
    private PaymentMethod paymentMethod;
    private String cookingInstructions;
    private String deliveryInstructions;

    private LocalDateTime orderDate;
    private String estimatedDeliveryTime;
}