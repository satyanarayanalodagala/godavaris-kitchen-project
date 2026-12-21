package com.godavariskitchen.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RestaurantConfigResponse {
    private Long id;
    private String restaurantName;
    private String gstNumber;
    private BigDecimal gstPercentage;
    private String contactPhone;
    private String supportEmail;
    private String address;
    private String openingTime;
    private String closingTime;
    private Double deliveryRadiusKm;
    private boolean acceptingOrders;
    private LocalDateTime updatedAt;
}