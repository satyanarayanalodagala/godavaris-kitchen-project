
package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.GoogleMapRequest;
import com.godavariskitchen.dto.response.GoogleMapResponse;
import com.godavariskitchen.service.GoogleMapService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/google-maps")
public class GoogleMapController {

    private final GoogleMapService googleMapService;

    public GoogleMapController(GoogleMapService googleMapService) {
        this.googleMapService = googleMapService;
    }

    @GetMapping("/active")
    public ResponseEntity<List<GoogleMapResponse>> getActiveGoogleMaps() {
        return ResponseEntity.ok(
                googleMapService.getActiveGoogleMaps());
    }

    @GetMapping
    public ResponseEntity<List<GoogleMapResponse>> getAllGoogleMaps() {
        return ResponseEntity.ok(
                googleMapService.getAllGoogleMaps());
    }

    @GetMapping("/{id}")
    public ResponseEntity<GoogleMapResponse> getGoogleMapById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                googleMapService.getGoogleMapById(id));
    }

    @PostMapping
    public ResponseEntity<GoogleMapResponse> createGoogleMap(
            @Valid @RequestBody GoogleMapRequest request) {

        GoogleMapResponse response =
                googleMapService.createGoogleMap(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<GoogleMapResponse> updateGoogleMap(
            @PathVariable Long id,
            @Valid @RequestBody GoogleMapRequest request) {

        return ResponseEntity.ok(
                googleMapService.updateGoogleMap(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGoogleMap(
            @PathVariable Long id) {

        googleMapService.deleteGoogleMap(id);

        return ResponseEntity.noContent().build();
    }
}
