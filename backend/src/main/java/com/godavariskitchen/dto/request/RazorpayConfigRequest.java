package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.PaymentGatewayMode;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RazorpayConfigRequest {

    @NotNull
    private Boolean razorpayEnabled;

    @NotNull
    private PaymentGatewayMode razorpayMode;

    @Size(max = 120)
    private String razorpayKeyId;

    @Size(max = 255)
    private String razorpayKeySecret;

    @Size(max = 255)
    private String razorpayWebhookSecret;
}