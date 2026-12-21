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

import com.godavariskitchen.dto.request.TaglineRequest;
import com.godavariskitchen.dto.response.TaglineResponse;
import com.godavariskitchen.service.TaglineService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/tagline")
@RequiredArgsConstructor
public class TaglineController {

    private final TaglineService taglineService;

    // ==========================================
    // PUBLIC — GET ACTIVE TAGLINE
    // ==========================================

    @GetMapping
    public ResponseEntity<TaglineResponse>
    getActiveTagline() {

        return ResponseEntity.ok(
                taglineService.getActiveTagline()
        );
    }

    // ==========================================
    // ADMIN — GET BY ID
    // ==========================================

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TaglineResponse>
    getTaglineById(@PathVariable Long id) {

        return ResponseEntity.ok(
                taglineService.getTaglineById(id)
        );
    }

    // ==========================================
    // ADMIN — CREATE
    // ==========================================

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TaglineResponse>
    createTagline(
            @Valid
            @RequestBody TaglineRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(taglineService.createTagline(request));
    }

    // ==========================================
    // ADMIN — UPDATE
    // ==========================================

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TaglineResponse>
    updateTagline(
            @PathVariable Long id,
            @Valid
            @RequestBody TaglineRequest request) {

        return ResponseEntity.ok(
                taglineService.updateTagline(id, request)
        );
    }

    // ==========================================
    // ADMIN — ACTIVATE
    // ==========================================

    @PutMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TaglineResponse>
    activateTagline(@PathVariable Long id) {

        return ResponseEntity.ok(
                taglineService.activateTagline(id)
        );
    }

    // ==========================================
    // ADMIN — DEACTIVATE
    // ==========================================

    @PutMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TaglineResponse>
    deactivateTagline(@PathVariable Long id) {

        return ResponseEntity.ok(
                taglineService.deactivateTagline(id)
        );
    }

    // ==========================================
    // ADMIN — DELETE
    // ==========================================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void>
    deleteTagline(@PathVariable Long id) {

        taglineService.deleteTagline(id);

        return ResponseEntity.noContent().build();
    }
}