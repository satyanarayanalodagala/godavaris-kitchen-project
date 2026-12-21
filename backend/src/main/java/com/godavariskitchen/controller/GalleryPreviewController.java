
package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.GalleryPreviewRequest;
import com.godavariskitchen.dto.response.GalleryPreviewResponse;
import com.godavariskitchen.service.GalleryPreviewService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/gallery-previews")
public class GalleryPreviewController {

    private final GalleryPreviewService galleryPreviewService;

    public GalleryPreviewController(
            GalleryPreviewService galleryPreviewService) {
        this.galleryPreviewService = galleryPreviewService;
    }

    // Public endpoint: get active gallery previews
    @GetMapping("/active")
    public ResponseEntity<List<GalleryPreviewResponse>>
            getActiveGalleryPreviews() {

        return ResponseEntity.ok(
                galleryPreviewService.getActiveGalleryPreviews()
        );
    }

    // Get all gallery previews
    @GetMapping
    public ResponseEntity<List<GalleryPreviewResponse>>
            getAllGalleryPreviews() {

        return ResponseEntity.ok(
                galleryPreviewService.getAllGalleryPreviews()
        );
    }

    // Get one gallery preview by ID
    @GetMapping("/{id}")
    public ResponseEntity<GalleryPreviewResponse>
            getGalleryPreviewById(@PathVariable Long id) {

        return ResponseEntity.ok(
                galleryPreviewService.getGalleryPreviewById(id)
        );
    }

    // Create a gallery preview
    @PostMapping
    public ResponseEntity<GalleryPreviewResponse>
            createGalleryPreview(
                    @Valid @RequestBody GalleryPreviewRequest request) {

        GalleryPreviewResponse response =
                galleryPreviewService.createGalleryPreview(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Update a gallery preview
    @PutMapping("/{id}")
    public ResponseEntity<GalleryPreviewResponse>
            updateGalleryPreview(
                    @PathVariable Long id,
                    @Valid @RequestBody GalleryPreviewRequest request) {

        return ResponseEntity.ok(
                galleryPreviewService.updateGalleryPreview(id, request)
        );
    }

    // Delete a gallery preview
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGalleryPreview(
            @PathVariable Long id) {

        galleryPreviewService.deleteGalleryPreview(id);

        return ResponseEntity.noContent().build();
    }
}
