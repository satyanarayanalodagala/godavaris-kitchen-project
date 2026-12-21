
package com.godavariskitchen.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.common.ApiResponse;
import com.godavariskitchen.dto.request.MenuReviewRequest;
import com.godavariskitchen.dto.response.MenuResponse;
import com.godavariskitchen.dto.response.MenuReviewResponse;
import com.godavariskitchen.service.MenuSortingService;

@RestController
@RequestMapping("/api/menu/sort")
public class MenuSortingController {

    private final MenuSortingService menuSortingService;

    public MenuSortingController(MenuSortingService menuSortingService) {
        this.menuSortingService = menuSortingService;
    }

    // ==========================================
    // FEATURE #68: SORT BY PRICE
    // ==========================================

    // Price: Low to High
    @GetMapping("/price/asc")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getMenuItemsByPriceLowToHigh() {

        List<MenuResponse> menuItems =
                menuSortingService.getMenuItemsByPriceLowToHigh();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Menu items sorted by price: Low to High")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // Price: High to Low
    @GetMapping("/price/desc")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getMenuItemsByPriceHighToLow() {

        List<MenuResponse> menuItems =
                menuSortingService.getMenuItemsByPriceHighToLow();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Menu items sorted by price: High to Low")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #69: SORT BY RATING
    // ==========================================

    // Rating: High to Low
    @GetMapping("/rating/desc")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getMenuItemsByRatingHighToLow() {

        List<MenuResponse> menuItems =
                menuSortingService.getMenuItemsByRatingHighToLow();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Menu items sorted by rating: High to Low")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // Rating: Low to High
    @GetMapping("/rating/asc")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getMenuItemsByRatingLowToHigh() {

        List<MenuResponse> menuItems =
                menuSortingService.getMenuItemsByRatingLowToHigh();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Menu items sorted by rating: Low to High")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #69: SUBMIT OR UPDATE REVIEW
    // ==========================================

    // Customer JWT required
    @PostMapping("/{menuId}/reviews")
    public ResponseEntity<ApiResponse<MenuReviewResponse>>
            submitOrUpdateReview(
                    @PathVariable Long menuId,
                    @Valid @RequestBody MenuReviewRequest request,
                    Authentication authentication) {

        MenuReviewResponse review =
                menuSortingService.submitOrUpdateReview(
                        menuId,
                        authentication.getName(),
                        request
                );

        ApiResponse<MenuReviewResponse> response =
                ApiResponse.<MenuReviewResponse>builder()
                        .success(true)
                        .message("Menu review submitted successfully")
                        .data(review)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #69: GET REVIEWS FOR MENU ITEM
    // ==========================================

    // Public endpoint
    @GetMapping("/{menuId}/reviews")
    public ResponseEntity<ApiResponse<List<MenuReviewResponse>>>
            getReviewsByMenuId(@PathVariable Long menuId) {

        List<MenuReviewResponse> reviews =
                menuSortingService.getReviewsByMenuId(menuId);

        ApiResponse<List<MenuReviewResponse>> response =
                ApiResponse.<List<MenuReviewResponse>>builder()
                        .success(true)
                        .message("Menu reviews retrieved successfully")
                        .data(reviews)
                        .build();

        return ResponseEntity.ok(response);
    }
}
