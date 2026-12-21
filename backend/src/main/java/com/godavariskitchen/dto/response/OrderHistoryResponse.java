package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.godavariskitchen.entity.Order;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.enums.PaymentMethod;
import com.godavariskitchen.util.CheckoutAdvancePolicy;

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
public class OrderHistoryResponse {

    private Long id;

    private Long customerId;

    private String orderNumber;

    private BigDecimal totalAmount;
    private PaymentMethod paymentMethod;
    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private String contactPhone;
    private BigDecimal requiredAdvanceAmount;

    // Display-only metadata. Existing order and payment fields are unchanged.
    private FirstItem firstItem;

    public record FirstItem(
            Long menuId,
            String itemName,
            String menuName,
            String category,
            String imageUrl
    ) {}

    private OrderStatus status;

    private LocalDateTime orderDate;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public static OrderHistoryResponse fromEntity(Order order) {

        return OrderHistoryResponse.builder()
                .id(order.getId())
                .customerId(order.getCustomerId())
                .orderNumber(order.getOrderNumber())
                .totalAmount(order.getTotalAmount())
                .paymentMethod(order.getPaymentMethod())
                .subtotal(order.getSubtotal())
                .discountAmount(order.getDiscountAmount())
                .contactPhone(order.getContactPhone())
                .requiredAdvanceAmount(order.getPaymentMethod() == PaymentMethod.RAZORPAY_ADVANCE_COD
                        && order.getTotalAmount() != null && order.getTotalAmount().signum() > 0
                        ? CheckoutAdvancePolicy.requiredAdvance(order.getTotalAmount()) : null)
                .status(order.getStatus())
                .orderDate(order.getOrderDate())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}