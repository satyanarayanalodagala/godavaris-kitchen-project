package com.godavariskitchen.dto.request;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryDispatchRequest {

    private Long orderOnlineId;

    @NotNull(message = "Customer ID is required")
    private Long customerId;

    @NotNull(message = "Saved delivery address ID is required")
    private Long addressId;

    @DecimalMin(value = "1.0", message = "Order subtotal must be greater than zero")
    private BigDecimal orderSubtotal;
 // Feature #120: Schedule Delivery (null = ASAP delivery)
    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime scheduledDeliveryTime;

    // Feature #121: Delivery Instructions
    private String deliveryInstructions;

    private Boolean contactlessDelivery;

    private String gatePassCode;

    private String alternatePhone;
}