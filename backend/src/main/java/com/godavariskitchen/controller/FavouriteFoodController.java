package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.FavouriteFoodRequest;
import com.godavariskitchen.dto.response.FavouriteFoodResponse;
import com.godavariskitchen.service.FavouriteFoodService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customer/favourite-foods")
@RequiredArgsConstructor
public class FavouriteFoodController {

    private final FavouriteFoodService favouriteFoodService;

    // ==========================================
    // ADD TO FAVOURITE FOODS
    // ==========================================

    @PostMapping
    public ResponseEntity<FavouriteFoodResponse> addToFavourites(
            @Valid @RequestBody FavouriteFoodRequest request,
            Authentication authentication) {

        FavouriteFoodResponse response =
                favouriteFoodService.addToFavourites(
                        authentication.getName(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // ==========================================
    // GET CUSTOMER FAVOURITE FOODS
    // ==========================================

    @GetMapping
    public ResponseEntity<List<FavouriteFoodResponse>> getFavourites(
            Authentication authentication) {

        return ResponseEntity.ok(
                favouriteFoodService.getFavourites(
                        authentication.getName()
                )
        );
    }

    // ==========================================
    // REMOVE FROM FAVOURITE FOODS
    // ==========================================

    @DeleteMapping("/{favouriteFoodId}")
    public ResponseEntity<Void> removeFromFavourites(
            @PathVariable Long favouriteFoodId,
            Authentication authentication) {

        favouriteFoodService.removeFromFavourites(
                authentication.getName(),
                favouriteFoodId
        );

        return ResponseEntity.noContent().build();
    }
}