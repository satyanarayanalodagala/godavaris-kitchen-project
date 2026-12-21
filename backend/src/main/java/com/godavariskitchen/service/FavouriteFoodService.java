package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.FavouriteFoodRequest;
import com.godavariskitchen.dto.response.FavouriteFoodResponse;

import java.util.List;

public interface FavouriteFoodService {

    // ==========================================
    // ADD TO FAVOURITE FOODS
    // ==========================================

    FavouriteFoodResponse addToFavourites(
            String email,
            FavouriteFoodRequest request
    );

    // ==========================================
    // GET CUSTOMER FAVOURITE FOODS
    // ==========================================

    List<FavouriteFoodResponse> getFavourites(
            String email
    );

    // ==========================================
    // REMOVE FROM FAVOURITE FOODS
    // ==========================================

    void removeFromFavourites(
            String email,
            Long favouriteFoodId
    );
}