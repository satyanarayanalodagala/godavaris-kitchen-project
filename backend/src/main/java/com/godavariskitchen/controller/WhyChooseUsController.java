
package com.godavariskitchen.controller;

import java.util.List;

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

import com.godavariskitchen.dto.request.WhyChooseUsRequest;
import com.godavariskitchen.dto.response.WhyChooseUsResponse;
import com.godavariskitchen.service.WhyChooseUsService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/why-choose-us")
@RequiredArgsConstructor
public class WhyChooseUsController {

    private final WhyChooseUsService whyChooseUsService;

    // Public: retrieve active reasons for the website
    @GetMapping("/active")
    public ResponseEntity<List<WhyChooseUsResponse>> getActiveWhyChooseUs() {
        return ResponseEntity.ok(
                whyChooseUsService.getActiveWhyChooseUs());
    }

    // Admin: retrieve all reasons
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<WhyChooseUsResponse>> getAllWhyChooseUs() {
        return ResponseEntity.ok(
                whyChooseUsService.getAllWhyChooseUs());
    }

    // Admin: retrieve one reason by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WhyChooseUsResponse> getWhyChooseUsById(
            @PathVariable Long id) {
        return ResponseEntity.ok(
                whyChooseUsService.getWhyChooseUsById(id));
    }

    // Admin: create a reason
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WhyChooseUsResponse> createWhyChooseUs(
            @Valid @RequestBody WhyChooseUsRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(whyChooseUsService.createWhyChooseUs(request));
    }

    // Admin: update a reason
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WhyChooseUsResponse> updateWhyChooseUs(
            @PathVariable Long id,
            @Valid @RequestBody WhyChooseUsRequest request) {
        return ResponseEntity.ok(
                whyChooseUsService.updateWhyChooseUs(id, request));
    }

    // Admin: delete a reason
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteWhyChooseUs(
            @PathVariable Long id) {
        whyChooseUsService.deleteWhyChooseUs(id);
        return ResponseEntity.noContent().build();
    }
}
