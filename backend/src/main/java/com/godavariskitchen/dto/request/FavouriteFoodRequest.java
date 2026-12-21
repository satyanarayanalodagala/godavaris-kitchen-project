package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FavouriteFoodRequest {

    // ==========================================
    // MENU ITEM
    // ==========================================

    @NotNull(message = "Menu ID is required")
    private Long menuId;
}