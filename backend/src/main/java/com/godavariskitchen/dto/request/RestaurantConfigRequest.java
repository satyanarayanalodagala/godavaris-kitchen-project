package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RestaurantConfigRequest {

    @NotBlank(message = "Restaurant name is required")
    @Size(max = 120)
    private String restaurantName;

    @Size(max = 30)
    private String gstNumber;

    @NotNull(message = "GST percentage is required")
    @DecimalMin(value = "0.0", message = "GST percentage cannot be negative")
    @DecimalMax(value = "50.0", message = "GST percentage cannot exceed 50%")
    private BigDecimal gstPercentage;

    @Size(max = 20)
    private String contactPhone;

    @Email(message = "Invalid support email")
    @Size(max = 120)
    private String supportEmail;

    @Size(max = 300)
    private String address;

    @Size(max = 20)
    private String openingTime;

    @Size(max = 20)
    private String closingTime;

    @NotNull(message = "Delivery radius in km is required")
    @Positive(message = "Delivery radius must be greater than zero")
    private Double deliveryRadiusKm;

    @Builder.Default
    private Boolean acceptingOrders = true;
}