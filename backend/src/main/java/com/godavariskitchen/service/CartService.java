package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.CartRequest;
import com.godavariskitchen.dto.request.CheckoutRequest;
import com.godavariskitchen.dto.request.SpecialInstructionsRequest;
import com.godavariskitchen.dto.response.CartItemResponse;
import com.godavariskitchen.dto.response.CartResponse;
import com.godavariskitchen.dto.response.CartValidationResponse;
import com.godavariskitchen.dto.response.OrderResponse;
import com.godavariskitchen.dto.response.OrderSummaryResponse;

public interface CartService {

    // Feature #72 - Add to Cart
    CartResponse addToCart(CartRequest request);

    // Get existing cart
    CartResponse getCart();

    // Feature #73 - Remove from Cart
    CartResponse removeFromCart(Long menuItemId);

    // Feature #74 - Update Quantity
    CartResponse updateQuantity(CartRequest request);

    // Feature #75 - Save for Later
    CartResponse saveForLater(Long menuItemId);

    // Feature #75 - Move Saved Item Back to Cart
    CartResponse moveToCart(Long menuItemId);

    // Feature #75 - View Saved Items
    List<CartItemResponse> getSavedItems();

    // Feature #76 - Apply Coupon
    CartResponse applyCoupon(String couponCode);

    // Feature #76 - Remove Coupon
    CartResponse removeCoupon();

    // Feature #79 - Order Summary
    OrderSummaryResponse getOrderSummary();

    // Feature #80 - Special Instructions
    CartResponse updateSpecialInstructions(SpecialInstructionsRequest request);

    // Feature #81 - Checkout
    OrderResponse checkout(CheckoutRequest request);

    // Feature #82 - Clear Cart
    CartResponse clearCart();

    // Feature #83 - Cart Validation
    CartValidationResponse validateCart();
}