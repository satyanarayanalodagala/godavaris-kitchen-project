package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.common.ApiResponse;
import com.godavariskitchen.dto.request.CartRequest;
import com.godavariskitchen.dto.request.CheckoutRequest;
import com.godavariskitchen.dto.request.SpecialInstructionsRequest;
import com.godavariskitchen.dto.response.CartItemResponse;
import com.godavariskitchen.dto.response.CartResponse;
import com.godavariskitchen.dto.response.CartValidationResponse;
import com.godavariskitchen.dto.response.OrderResponse;
import com.godavariskitchen.dto.response.OrderSummaryResponse;
import com.godavariskitchen.service.CartService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/cart")
@Validated
@PreAuthorize("hasRole('CUSTOMER')")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    // ==========================================
    // ADD TO CART - FEATURE #72
    // ==========================================

    @PostMapping("/add")
    public ResponseEntity<ApiResponse<CartResponse>> addToCart(
            @Valid @RequestBody CartRequest request) {

        CartResponse cart = cartService.addToCart(request);

        ApiResponse<CartResponse> response =
                ApiResponse.<CartResponse>builder()
                        .success(true)
                        .message("Item added to cart successfully")
                        .data(cart)
                        .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ==========================================
    // GET CART
    // ==========================================

    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> getCart() {

        CartResponse cart = cartService.getCart();

        ApiResponse<CartResponse> response =
                ApiResponse.<CartResponse>builder()
                        .success(true)
                        .message("Cart fetched successfully")
                        .data(cart)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // REMOVE FROM CART - FEATURE #73
    // ==========================================

    @DeleteMapping("/remove")
    public ResponseEntity<ApiResponse<CartResponse>> removeFromCart(
            @RequestParam Long menuItemId) {

        CartResponse cart = cartService.removeFromCart(menuItemId);

        ApiResponse<CartResponse> response =
                ApiResponse.<CartResponse>builder()
                        .success(true)
                        .message("Item removed from cart successfully")
                        .data(cart)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // UPDATE QUANTITY - FEATURE #74
    // ==========================================

    @PutMapping("/update-quantity")
    public ResponseEntity<ApiResponse<CartResponse>> updateQuantity(
            @Valid @RequestBody CartRequest request) {

        CartResponse cart = cartService.updateQuantity(request);

        ApiResponse<CartResponse> response =
                ApiResponse.<CartResponse>builder()
                        .success(true)
                        .message("Cart item quantity updated successfully")
                        .data(cart)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // SAVE FOR LATER - FEATURE #75
    // ==========================================

    @PutMapping("/save-for-later")
    public ResponseEntity<ApiResponse<CartResponse>> saveForLater(
            @RequestParam Long menuItemId) {

        CartResponse cart = cartService.saveForLater(menuItemId);

        ApiResponse<CartResponse> response =
                ApiResponse.<CartResponse>builder()
                        .success(true)
                        .message("Item saved for later successfully")
                        .data(cart)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // MOVE SAVED ITEM TO CART - FEATURE #75
    // ==========================================

    @PutMapping("/move-to-cart")
    public ResponseEntity<ApiResponse<CartResponse>> moveToCart(
            @RequestParam Long menuItemId) {

        CartResponse cart = cartService.moveToCart(menuItemId);

        ApiResponse<CartResponse> response =
                ApiResponse.<CartResponse>builder()
                        .success(true)
                        .message("Item moved to cart successfully")
                        .data(cart)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET SAVED ITEMS - FEATURE #75
    // ==========================================

    @GetMapping("/saved-items")
    public ResponseEntity<ApiResponse<List<CartItemResponse>>> getSavedItems() {

        List<CartItemResponse> savedItems = cartService.getSavedItems();

        ApiResponse<List<CartItemResponse>> response =
                ApiResponse.<List<CartItemResponse>>builder()
                        .success(true)
                        .message("Saved items fetched successfully")
                        .data(savedItems)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // APPLY COUPON - FEATURE #76
    // ==========================================

    @PutMapping("/apply-coupon")
    public ResponseEntity<ApiResponse<CartResponse>> applyCoupon(
            @RequestParam String code) {

        CartResponse cart = cartService.applyCoupon(code);

        ApiResponse<CartResponse> response =
                ApiResponse.<CartResponse>builder()
                        .success(true)
                        .message("Coupon applied successfully")
                        .data(cart)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // REMOVE COUPON - FEATURE #76
    // ==========================================

    @DeleteMapping("/remove-coupon")
    public ResponseEntity<ApiResponse<CartResponse>> removeCoupon() {

        CartResponse cart = cartService.removeCoupon();

        ApiResponse<CartResponse> response =
                ApiResponse.<CartResponse>builder()
                        .success(true)
                        .message("Coupon removed successfully")
                        .data(cart)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // ORDER SUMMARY - FEATURE #79
    // ==========================================

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<OrderSummaryResponse>> getOrderSummary() {

        OrderSummaryResponse summary = cartService.getOrderSummary();

        ApiResponse<OrderSummaryResponse> response =
                ApiResponse.<OrderSummaryResponse>builder()
                        .success(true)
                        .message("Order summary fetched successfully")
                        .data(summary)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // SPECIAL INSTRUCTIONS - FEATURE #80
    // ==========================================

    @PutMapping("/instructions")
    public ResponseEntity<ApiResponse<CartResponse>> updateSpecialInstructions(
            @Valid @RequestBody SpecialInstructionsRequest request) {

        CartResponse cart = cartService.updateSpecialInstructions(request);

        ApiResponse<CartResponse> response =
                ApiResponse.<CartResponse>builder()
                        .success(true)
                        .message("Special instructions updated successfully")
                        .data(cart)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CHECKOUT - FEATURE #81
    // ==========================================

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<OrderResponse>> checkout(
            @Valid @RequestBody CheckoutRequest request) {

        OrderResponse orderResponse = cartService.checkout(request);

        ApiResponse<OrderResponse> response =
                ApiResponse.<OrderResponse>builder()
                        .success(true)
                        .message("Checkout created. Complete the 50% advance payment before confirmation.")
                        .data(orderResponse)
                        .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ==========================================
    // CLEAR CART - FEATURE #82
    // ==========================================

    @DeleteMapping("/clear")
    public ResponseEntity<ApiResponse<CartResponse>> clearCart() {

        CartResponse cart = cartService.clearCart();

        ApiResponse<CartResponse> response =
                ApiResponse.<CartResponse>builder()
                        .success(true)
                        .message("Cart cleared successfully")
                        .data(cart)
                        .build();

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CART VALIDATION - FEATURE #83
    // ==========================================

    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<CartValidationResponse>> validateCart() {

        CartValidationResponse validation = cartService.validateCart();

        ApiResponse<CartValidationResponse> response =
                ApiResponse.<CartValidationResponse>builder()
                        .success(true)
                        .message("Cart validation completed successfully")
                        .data(validation)
                        .build();

        return ResponseEntity.ok(response);
    }
}