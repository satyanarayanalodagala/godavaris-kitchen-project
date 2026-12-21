package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WishlistRequest {

    // ==========================================
    // MENU ITEM
    // ==========================================

    @NotNull(message = "Menu ID is required")
    @Positive(message = "Menu ID must be a positive number")
    private Long menuId;
}