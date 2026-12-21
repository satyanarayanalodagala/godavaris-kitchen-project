
package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.AboutRestaurantRequest;
import com.godavariskitchen.dto.response.AboutRestaurantResponse;
import com.godavariskitchen.service.AboutRestaurantService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/about-restaurant")
public class AboutRestaurantController {

    private final AboutRestaurantService aboutRestaurantService;

    public AboutRestaurantController(
            AboutRestaurantService aboutRestaurantService) {
        this.aboutRestaurantService = aboutRestaurantService;
    }

    // Create an About Restaurant record
    @PostMapping
    public ResponseEntity<AboutRestaurantResponse> createAboutRestaurant(
            @Valid @RequestBody AboutRestaurantRequest request) {

        AboutRestaurantResponse response =
                aboutRestaurantService.createAboutRestaurant(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all About Restaurant records
    @GetMapping
    public ResponseEntity<List<AboutRestaurantResponse>> getAllAboutRestaurants() {
        return ResponseEntity.ok(
                aboutRestaurantService.getAllAboutRestaurants());
    }

    // Get only active About Restaurant records
    @GetMapping("/active")
    public ResponseEntity<List<AboutRestaurantResponse>> getActiveAboutRestaurants() {
        return ResponseEntity.ok(
                aboutRestaurantService.getActiveAboutRestaurants());
    }

    // Get a record by ID
    @GetMapping("/{id}")
    public ResponseEntity<AboutRestaurantResponse> getAboutRestaurantById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                aboutRestaurantService.getAboutRestaurantById(id));
    }

    // Update an existing record
    @PutMapping("/{id}")
    public ResponseEntity<AboutRestaurantResponse> updateAboutRestaurant(
            @PathVariable Long id,
            @Valid @RequestBody AboutRestaurantRequest request) {

        return ResponseEntity.ok(
                aboutRestaurantService.updateAboutRestaurant(id, request));
    }

    // Delete a record
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAboutRestaurant(
            @PathVariable Long id) {

        aboutRestaurantService.deleteAboutRestaurant(id);
        return ResponseEntity.noContent().build();
    }
}
