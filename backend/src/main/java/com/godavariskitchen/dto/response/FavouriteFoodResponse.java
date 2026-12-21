package com.godavariskitchen.dto.response;

import com.godavariskitchen.entity.FavouriteFood;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class FavouriteFoodResponse {

    private Long id;

    private Long menuId;

    private String menuName;

    private Boolean active;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ==========================================
    // ENTITY → RESPONSE
    // ==========================================

    public static FavouriteFoodResponse fromEntity(
            FavouriteFood favouriteFood) {

        return FavouriteFoodResponse.builder()
                .id(favouriteFood.getId())
                .menuId(
                        favouriteFood.getMenu().getId()
                )
                .menuName(
                        favouriteFood.getMenu().getName()
                )
                .active(
                        favouriteFood.getActive()
                )
                .createdAt(
                        favouriteFood.getCreatedAt()
                )
                .updatedAt(
                        favouriteFood.getUpdatedAt()
                )
                .build();
    }
}