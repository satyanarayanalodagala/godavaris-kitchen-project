package com.godavariskitchen.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.RestaurantNameRequest;
import com.godavariskitchen.dto.response.RestaurantNameResponse;
import com.godavariskitchen.service.RestaurantNameService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/restaurant-name")
@RequiredArgsConstructor
public class RestaurantNameController {

    private final RestaurantNameService restaurantNameService;

    // ==========================================
    // PUBLIC — GET ACTIVE RESTAURANT NAME
    // ==========================================

    @GetMapping
    public ResponseEntity<RestaurantNameResponse>
    getActiveRestaurantName() {

        return ResponseEntity.ok(
                restaurantNameService
                        .getActiveRestaurantName()
        );
    }

    // ==========================================
    // ADMIN — GET BY ID
    // ==========================================

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RestaurantNameResponse>
    getRestaurantNameById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                restaurantNameService
                        .getRestaurantNameById(id)
        );
    }

    // ==========================================
    // ADMIN — CREATE
    // ==========================================

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RestaurantNameResponse>
    createRestaurantName(
            @Valid
            @RequestBody RestaurantNameRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        restaurantNameService
                                .createRestaurantName(request)
                );
    }

    // ==========================================
    // ADMIN — UPDATE
    // ==========================================

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RestaurantNameResponse>
    updateRestaurantName(
            @PathVariable Long id,
            @Valid
            @RequestBody RestaurantNameRequest request) {

        return ResponseEntity.ok(
                restaurantNameService
                        .updateRestaurantName(
                                id,
                                request
                        )
        );
    }

    // ==========================================
    // ADMIN — ACTIVATE
    // ==========================================

    @PutMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RestaurantNameResponse>
    activateRestaurantName(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                restaurantNameService
                        .activateRestaurantName(id)
        );
    }

    // ==========================================
    // ADMIN — DEACTIVATE
    // ==========================================

    @PutMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RestaurantNameResponse>
    deactivateRestaurantName(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                restaurantNameService
                        .deactivateRestaurantName(id)
        );
    }

    // ==========================================
    // ADMIN — DELETE
    // ==========================================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void>
    deleteRestaurantName(
            @PathVariable Long id) {

        restaurantNameService
                .deleteRestaurantName(id);

        return ResponseEntity.noContent().build();
    }
}