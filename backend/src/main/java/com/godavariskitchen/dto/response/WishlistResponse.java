package com.godavariskitchen.dto.response;

import com.godavariskitchen.entity.Wishlist;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class WishlistResponse {

    private Long id;

    private Long menuId;

    private String menuName;

    private Boolean active;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public static WishlistResponse fromEntity(
            Wishlist wishlist
    ) {

        return WishlistResponse.builder()
                .id(wishlist.getId())
                .menuId(wishlist.getMenu().getId())
                .menuName(wishlist.getMenu().getName())
                .active(wishlist.getActive())
                .createdAt(wishlist.getCreatedAt())
                .updatedAt(wishlist.getUpdatedAt())
                .build();
    }
}