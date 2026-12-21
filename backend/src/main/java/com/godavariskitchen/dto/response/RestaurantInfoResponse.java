package com.godavariskitchen.dto.response;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RestaurantInfoResponse {

    private String restaurantName;
    private String tagline;
    private String cuisineType;
    private String fssaiNumber;
    private String gstNumber;
    private String currencyCode;
    private Instant updatedAt;
}