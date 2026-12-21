package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerifyDeliveryOtpRequest {

    @NotBlank(message = "4-digit delivery OTP is required")
    @Pattern(regexp = "^\\d{4}$", message = "Delivery OTP must be a 4-digit numeric code")
    private String otp;

    private String handoverNote;
}