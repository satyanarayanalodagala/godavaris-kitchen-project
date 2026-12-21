package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.WishlistRequest;
import com.godavariskitchen.dto.response.WishlistResponse;

import java.util.List;

public interface WishlistService {

    // ==========================================
    // ADD TO WISHLIST
    // ==========================================

    WishlistResponse addToWishlist(
            String email,
            WishlistRequest request
    );

    // ==========================================
    // GET CUSTOMER WISHLIST
    // ==========================================

    List<WishlistResponse> getWishlist(
            String email
    );

    // ==========================================
    // REMOVE FROM WISHLIST
    // ==========================================

    void removeFromWishlist(
            String email,
            Long wishlistId
    );
}