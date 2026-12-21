package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DeliveryOtpVerifyRequest {

    @NotBlank(message = "OTP is required")
    private String otp;

    private Double latitude;

    private Double longitude;
}