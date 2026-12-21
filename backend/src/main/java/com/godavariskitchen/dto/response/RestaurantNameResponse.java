package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.godavariskitchen.entity.RestaurantName;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RestaurantNameResponse {

    private Long id;

    private String name;

    private Boolean active;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public static RestaurantNameResponse fromEntity(
            RestaurantName restaurantName) {

        return RestaurantNameResponse.builder()
                .id(restaurantName.getId())
                .name(restaurantName.getName())
                .active(restaurantName.getActive())
                .createdAt(restaurantName.getCreatedAt())
                .updatedAt(restaurantName.getUpdatedAt())
                .build();
    }
}