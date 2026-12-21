package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.WishlistRequest;
import com.godavariskitchen.dto.response.WishlistResponse;
import com.godavariskitchen.service.WishlistService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customer/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    // ==========================================
    // ADD TO WISHLIST
    // ==========================================

    @PostMapping
    public ResponseEntity<WishlistResponse> addToWishlist(
            @Valid @RequestBody WishlistRequest request,
            Authentication authentication) {

        WishlistResponse response =
                wishlistService.addToWishlist(
                        authentication.getName(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // ==========================================
    // GET CUSTOMER WISHLIST
    // ==========================================

    @GetMapping
    public ResponseEntity<List<WishlistResponse>> getWishlist(
            Authentication authentication) {

        return ResponseEntity.ok(
                wishlistService.getWishlist(
                        authentication.getName()
                )
        );
    }

    // ==========================================
    // REMOVE FROM WISHLIST
    // ==========================================

    @DeleteMapping("/{wishlistId}")
    public ResponseEntity<Void> removeFromWishlist(
            @PathVariable Long wishlistId,
            Authentication authentication) {

        wishlistService.removeFromWishlist(
                authentication.getName(),
                wishlistId
        );

        return ResponseEntity.noContent().build();
    }
}