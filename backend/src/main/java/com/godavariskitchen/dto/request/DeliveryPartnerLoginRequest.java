package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DeliveryPartnerLoginRequest {

    @NotBlank(message = "Email, phone, or partner code is required")
    private String identifier;

    @NotBlank(message = "Password is required")
    private String password;

    private Double currentLatitude;

    private Double currentLongitude;
}