
package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.common.ApiResponse;
import com.godavariskitchen.dto.request.MenuRequest;
import com.godavariskitchen.dto.response.MenuResponse;
import com.godavariskitchen.enums.MenuCategory;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.MenuService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/menu")
@Validated
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    // ==========================================
    // FEATURE #40: EXPLORE OUR MENU
    // Active and available menu items
    // ==========================================

    @GetMapping("/explore")
    public ResponseEntity<ApiResponse<List<MenuResponse>>> exploreMenu() {

        List<MenuResponse> menuItems = menuService.getExploreMenu();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Explore menu fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #63: GET POPULAR MENU ITEMS
    // Ranked by delivered order quantities
    // ==========================================

    @GetMapping("/popular")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getPopularMenuItems() {

        List<MenuResponse> menuItems =
                menuService.getPopularMenuItems();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Popular menu items fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #64: GET RECOMMENDED MENU ITEMS
    // Customer-specific recommendations
    // Requires authenticated customer
    // ==========================================

    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/recommended")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getRecommendedMenuItems(
                    @AuthenticationPrincipal
                    CustomUserDetails userDetails) {

        Long customerId = userDetails.getUser().getId();

        List<MenuResponse> menuItems =
                menuService.getRecommendedMenuItems(customerId);

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Recommended menu items fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #65: GET FEATURED MENU ITEMS
    // Active, available and in-stock featured dishes
    // Ordered by featured priority
    // Public endpoint
    // ==========================================

    @GetMapping("/featured")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getFeaturedMenuItems() {

        List<MenuResponse> menuItems =
                menuService.getFeaturedMenuItems();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Featured menu items fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #66: GET SEASONAL MENU ITEMS
    // Currently active, available and in-stock seasonal dishes
    // Public endpoint
    // ==========================================

    @GetMapping("/seasonal")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getSeasonalMenuItems() {

        List<MenuResponse> menuItems =
                menuService.getSeasonalMenuItems();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Seasonal menu items fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #67: GET SCHEDULED MENU ITEMS
    // Currently scheduled, active, available and in-stock dishes
    // Public endpoint
    // ==========================================

    @GetMapping("/scheduled")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getScheduledMenuItems() {

        List<MenuResponse> menuItems =
                menuService.getScheduledMenuItems();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Scheduled menu items fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET ALL ACTIVE MENU ITEMS
    // ==========================================

    @GetMapping
    public ResponseEntity<ApiResponse<List<MenuResponse>>> getAllMenuItems() {

        List<MenuResponse> menuItems = menuService.getAllMenuItems();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Menu items fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #60: GET AVAILABLE MENU ITEMS
    // ==========================================

    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<MenuResponse>>> getAvailableMenuItems() {

        List<MenuResponse> menuItems = menuService.getAvailableMenuItems();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Available menu items fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #60: GET AVAILABLE MENU ITEMS BY CATEGORY
    // ==========================================

    @GetMapping("/available/category/{category}")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getAvailableMenuItemsByCategory(
                    @PathVariable MenuCategory category) {

        List<MenuResponse> menuItems =
                menuService.getAvailableMenuItemsByCategory(category);

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Available menu items fetched by category successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET VEGETARIAN MENU ITEMS
    // ==========================================

    @GetMapping("/vegetarian")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getVegetarianMenuItems() {

        List<MenuResponse> menuItems =
                menuService.getVegetarianMenuItems();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Vegetarian menu items fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #57: GET NON-VEGETARIAN MENU ITEMS
    // ==========================================

    @GetMapping("/non-vegetarian")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getNonVegetarianMenuItems() {

        List<MenuResponse> menuItems =
                menuService.getNonVegetarianMenuItems();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Non-vegetarian menu items fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #43: GET CHEF'S RECOMMENDATIONS
    // Active dishes marked as signature dishes
    // ==========================================

    @GetMapping("/signature")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getSignatureMenuItems() {

        List<MenuResponse> menuItems =
                menuService.getSignatureMenuItems();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Signature dishes fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // FEATURE #43: GET AVAILABLE CHEF'S RECOMMENDATIONS
    // Active and available signature dishes only
    // ==========================================

    @GetMapping("/signature/available")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getAvailableSignatureMenuItems() {

        List<MenuResponse> menuItems =
                menuService.getAvailableSignatureMenuItems();

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Available signature dishes fetched successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET MENU ITEMS BY CATEGORY
    // ==========================================

    @GetMapping("/category/{category}")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            getMenuItemsByCategory(
                    @PathVariable MenuCategory category) {

        List<MenuResponse> menuItems =
                menuService.getMenuItemsByCategory(category);

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Menu items fetched by category successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // SEARCH MENU ITEMS
    // ==========================================

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<MenuResponse>>>
            searchMenuItems(
                    @RequestParam
                    @NotBlank(message = "Search name cannot be blank")
                    @Size(max = 100, message = "Search name must not exceed 100 characters")
                    String name) {

        List<MenuResponse> menuItems =
                menuService.searchMenuItems(name);

        ApiResponse<List<MenuResponse>> response =
                ApiResponse.<List<MenuResponse>>builder()
                        .success(true)
                        .message("Menu search completed successfully")
                        .data(menuItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET MENU ITEM BY ID
    // ==========================================

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MenuResponse>>
            getMenuItem(
                    @PathVariable
                    @Positive(message = "Menu item ID must be positive")
                    Long id) {

        MenuResponse menuItem = menuService.getMenuItem(id);

        ApiResponse<MenuResponse> response =
                ApiResponse.<MenuResponse>builder()
                        .success(true)
                        .message("Menu item fetched successfully")
                        .data(menuItem)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CREATE MENU ITEM
    // ==========================================

    @PostMapping
    public ResponseEntity<ApiResponse<MenuResponse>>
            createMenuItem(
                    @Valid @RequestBody MenuRequest request) {

        MenuResponse menuItem = menuService.createMenuItem(request);

        ApiResponse<MenuResponse> response =
                ApiResponse.<MenuResponse>builder()
                        .success(true)
                        .message("Menu item created successfully")
                        .data(menuItem)
                        .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ==========================================
    // UPDATE MENU ITEM
    // ==========================================

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<MenuResponse>>
            updateMenuItem(
                    @PathVariable
                    @Positive(message = "Menu item ID must be positive")
                    Long id,
                    @Valid @RequestBody MenuRequest request) {

        MenuResponse menuItem =
                menuService.updateMenuItem(id, request);

        ApiResponse<MenuResponse> response =
                ApiResponse.<MenuResponse>builder()
                        .success(true)
                        .message("Menu item updated successfully")
                        .data(menuItem)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // DELETE / DEACTIVATE MENU ITEM
    // ==========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>>
            deleteMenuItem(
                    @PathVariable
                    @Positive(message = "Menu item ID must be positive")
                    Long id) {

        menuService.deleteMenuItem(id);

        ApiResponse<Void> response =
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Menu item deleted successfully")
                        .build();

        return ResponseEntity.ok(response);
    }
}
