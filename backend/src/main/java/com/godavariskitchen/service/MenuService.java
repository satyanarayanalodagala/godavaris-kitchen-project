
package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.MenuRequest;
import com.godavariskitchen.dto.response.MenuResponse;
import com.godavariskitchen.enums.MenuCategory;

public interface MenuService {

    // ==========================================
    // CREATE
    // ==========================================

    MenuResponse createMenuItem(MenuRequest request);

    // ==========================================
    // GET BY ID
    // ==========================================

    MenuResponse getMenuItem(Long id);

    // ==========================================
    // GET ALL ACTIVE
    // ==========================================

    List<MenuResponse> getAllMenuItems();

    // ==========================================
    // FEATURE #40: EXPLORE OUR MENU
    // ==========================================

    List<MenuResponse> getExploreMenu();

    // ==========================================
    // GET AVAILABLE
    // ==========================================

    List<MenuResponse> getAvailableMenuItems();

    // ==========================================
    // GET VEGETARIAN
    // ==========================================

    List<MenuResponse> getVegetarianMenuItems();

    // ==========================================
    // FEATURE #57: GET NON-VEGETARIAN
    // ==========================================

    List<MenuResponse> getNonVegetarianMenuItems();

    // ==========================================
    // SEARCH BY NAME
    // ==========================================

    List<MenuResponse> searchMenuItems(String name);

    // ==========================================
    // GET BY CATEGORY
    // ==========================================

    List<MenuResponse> getMenuItemsByCategory(
            MenuCategory category
    );

    // ==========================================
    // GET AVAILABLE BY CATEGORY
    // ==========================================

    List<MenuResponse> getAvailableMenuItemsByCategory(
            MenuCategory category
    );

    // ==========================================
    // FEATURE #43: CHEF'S RECOMMENDATIONS
    // ==========================================

    List<MenuResponse> getSignatureMenuItems();

    List<MenuResponse> getAvailableSignatureMenuItems();

    // ==========================================
    // FEATURE #63: POPULAR ITEMS
    // ==========================================

    List<MenuResponse> getPopularMenuItems();

    // ==========================================
    // FEATURE #64: RECOMMENDED ITEMS
    // ==========================================

    List<MenuResponse> getRecommendedMenuItems(Long customerId);

    // ==========================================
    // FEATURE #65: FEATURED DISHES
    // ==========================================

    List<MenuResponse> getFeaturedMenuItems();

    // ==========================================
    // FEATURE #66: SEASONAL MENU
    // ==========================================

    List<MenuResponse> getSeasonalMenuItems();

    // ==========================================
    // FEATURE #67: MENU SCHEDULING
    // ==========================================

    List<MenuResponse> getScheduledMenuItems();

    // ==========================================
    // UPDATE
    // ==========================================

    MenuResponse updateMenuItem(
            Long id,
            MenuRequest request
    );

    // ==========================================
    // DELETE / DEACTIVATE
    // ==========================================

    void deleteMenuItem(Long id);
}
