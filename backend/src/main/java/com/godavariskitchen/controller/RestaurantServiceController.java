
package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.RestaurantServiceRequest;
import com.godavariskitchen.dto.response.RestaurantServiceResponse;
import com.godavariskitchen.service.RestaurantServiceService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/restaurant-services")
public class RestaurantServiceController {

    private final RestaurantServiceService serviceService;

    public RestaurantServiceController(
            RestaurantServiceService serviceService) {
        this.serviceService = serviceService;
    }

    @GetMapping("/active")
    public ResponseEntity<List<RestaurantServiceResponse>> getActiveServices() {
        return ResponseEntity.ok(serviceService.getActiveServices());
    }

    @GetMapping
    public ResponseEntity<List<RestaurantServiceResponse>> getAllServices() {
        return ResponseEntity.ok(serviceService.getAllServices());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RestaurantServiceResponse> getServiceById(
            @PathVariable Long id) {
        return ResponseEntity.ok(serviceService.getServiceById(id));
    }

    @PostMapping
    public ResponseEntity<RestaurantServiceResponse> createService(
            @Valid @RequestBody RestaurantServiceRequest request) {

        RestaurantServiceResponse response =
                serviceService.createService(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<RestaurantServiceResponse> updateService(
            @PathVariable Long id,
            @Valid @RequestBody RestaurantServiceRequest request) {

        return ResponseEntity.ok(
                serviceService.updateService(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteService(@PathVariable Long id) {
        serviceService.deleteService(id);
        return ResponseEntity.noContent().build();
    }
}
