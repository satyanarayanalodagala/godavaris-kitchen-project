
package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.RestaurantStoryRequest;
import com.godavariskitchen.dto.response.RestaurantStoryResponse;
import com.godavariskitchen.service.RestaurantStoryService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/restaurant-stories")
public class RestaurantStoryController {

    private final RestaurantStoryService restaurantStoryService;

    public RestaurantStoryController(
            RestaurantStoryService restaurantStoryService) {
        this.restaurantStoryService = restaurantStoryService;
    }

    // Get all stories (including inactive stories)
    @GetMapping
    public ResponseEntity<List<RestaurantStoryResponse>> getAllStories() {
        return ResponseEntity.ok(
                restaurantStoryService.getAllRestaurantStories());
    }

    // Get active stories for public display
    @GetMapping("/active")
    public ResponseEntity<List<RestaurantStoryResponse>> getActiveStories() {
        return ResponseEntity.ok(
                restaurantStoryService.getActiveRestaurantStories());
    }

    // Get one story by ID
    @GetMapping("/{id}")
    public ResponseEntity<RestaurantStoryResponse> getStoryById(
            @PathVariable Long id) {
        return ResponseEntity.ok(
                restaurantStoryService.getRestaurantStoryById(id));
    }

    // Create a story
    @PostMapping
    public ResponseEntity<RestaurantStoryResponse> createStory(
            @Valid @RequestBody RestaurantStoryRequest request) {
        RestaurantStoryResponse response =
                restaurantStoryService.createRestaurantStory(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Update a story
    @PutMapping("/{id}")
    public ResponseEntity<RestaurantStoryResponse> updateStory(
            @PathVariable Long id,
            @Valid @RequestBody RestaurantStoryRequest request) {
        return ResponseEntity.ok(
                restaurantStoryService.updateRestaurantStory(id, request));
    }

    // Delete a story
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStory(@PathVariable Long id) {
        restaurantStoryService.deleteRestaurantStory(id);
        return ResponseEntity.noContent().build();
    }
}
