
package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.response.MenuResponse;
import com.godavariskitchen.dto.request.MenuReviewRequest;
import com.godavariskitchen.dto.response.MenuReviewResponse;

public interface MenuSortingService {

    // ==========================================
    // FEATURE #68: SORT MENU ITEMS BY PRICE
    // ==========================================

    // Sort active menu items from lowest price to highest
    List<MenuResponse> getMenuItemsByPriceLowToHigh();

    // Sort active menu items from highest price to lowest
    List<MenuResponse> getMenuItemsByPriceHighToLow();


    // ==========================================
    // FEATURE #69: SORT MENU ITEMS BY RATING
    // ==========================================

    // Sort active menu items from highest average rating to lowest
    List<MenuResponse> getMenuItemsByRatingHighToLow();

    // Sort active menu items from lowest average rating to highest
    List<MenuResponse> getMenuItemsByRatingLowToHigh();

    // Submit a new review or update the customer's existing review
    MenuReviewResponse submitOrUpdateReview(
            Long menuId,
            String customerEmail,
            MenuReviewRequest request
    );

    // Get all reviews for a menu item
    List<MenuReviewResponse> getReviewsByMenuId(Long menuId);
}
