package com.godavariskitchen.dto.request;

import java.math.BigDecimal;

import com.godavariskitchen.enums.PaymentMode;
import com.godavariskitchen.enums.PaymentOrderType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePaymentOrderRequest {

    @NotNull(message = "Customer ID is required")
    private Long customerId;

    @NotBlank(message = "Customer name is required")
    private String customerName;

    @NotBlank(message = "Customer email is required")
    @Email(message = "Invalid email format")
    private String customerEmail;

    @NotBlank(message = "Customer phone is required")
    private String customerPhone;

    @NotNull(message = "Order type is required")
    private PaymentOrderType orderType;

    @NotNull(message = "Reference order ID is required")
    private Long referenceOrderId;

    @NotNull(message = "Taxable order amount is required")
    @DecimalMin(value = "1.00", message = "Taxable amount must be at least ₹1.00")
    private BigDecimal taxableAmount;

    @NotNull(message = "Payment mode is required")
    private PaymentMode paymentMode;

    // Optional: true to allow split/partial payment (#136)
    private Boolean allowPartialPayment;

    // Optional: initial installment amount when allowPartialPayment = true
    @DecimalMin(value = "1.00", message = "Initial payment amount must be at least ₹1.00")
    private BigDecimal initialPayAmount;

    private String notes;
}