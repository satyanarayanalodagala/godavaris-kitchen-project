package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryInstructionsRequest {

    @NotBlank(message = "Delivery instructions cannot be blank")
    private String deliveryInstructions;

    private Boolean contactlessDelivery;

    private String gatePassCode;

    private String alternatePhone;
}