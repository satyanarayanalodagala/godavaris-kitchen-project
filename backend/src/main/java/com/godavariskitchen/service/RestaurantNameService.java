package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.RestaurantNameRequest;
import com.godavariskitchen.dto.response.RestaurantNameResponse;

public interface RestaurantNameService {

    // ==========================================
    // GET ACTIVE RESTAURANT NAME
    // ==========================================

    RestaurantNameResponse getActiveRestaurantName();

    // ==========================================
    // GET RESTAURANT NAME BY ID
    // ==========================================

    RestaurantNameResponse getRestaurantNameById(
            Long id
    );

    // ==========================================
    // CREATE RESTAURANT NAME
    // ==========================================

    RestaurantNameResponse createRestaurantName(
            RestaurantNameRequest request
    );

    // ==========================================
    // UPDATE RESTAURANT NAME
    // ==========================================

    RestaurantNameResponse updateRestaurantName(
            Long id,
            RestaurantNameRequest request
    );

    // ==========================================
    // ACTIVATE RESTAURANT NAME
    // ==========================================

    RestaurantNameResponse activateRestaurantName(
            Long id
    );

    // ==========================================
    // DEACTIVATE RESTAURANT NAME
    // ==========================================

    RestaurantNameResponse deactivateRestaurantName(
            Long id
    );

    // ==========================================
    // DELETE RESTAURANT NAME
    // ==========================================

    void deleteRestaurantName(
            Long id
    );
}