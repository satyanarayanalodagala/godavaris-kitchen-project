
package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.request.GalleryPreviewRequest;
import com.godavariskitchen.dto.response.GalleryPreviewResponse;
import com.godavariskitchen.entity.GalleryPreview;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.GalleryPreviewRepository;
import com.godavariskitchen.service.GalleryPreviewService;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GalleryPreviewServiceImpl implements GalleryPreviewService {

    private final GalleryPreviewRepository galleryPreviewRepository;

    public GalleryPreviewServiceImpl(
            GalleryPreviewRepository galleryPreviewRepository) {
        this.galleryPreviewRepository = galleryPreviewRepository;
    }

    @Override
    public GalleryPreviewResponse createGalleryPreview(
            GalleryPreviewRequest request) {

        GalleryPreview galleryPreview = new GalleryPreview();

        galleryPreview.setTitle(request.getTitle());
        galleryPreview.setImageUrl(request.getImageUrl());
        galleryPreview.setDescription(request.getDescription());

        galleryPreview.setActive(
                request.getActive() == null
                        ? true
                        : request.getActive()
        );

        GalleryPreview savedGalleryPreview =
                galleryPreviewRepository.save(galleryPreview);

        return GalleryPreviewResponse.fromEntity(savedGalleryPreview);
    }

    @Override
    public List<GalleryPreviewResponse> getAllGalleryPreviews() {
        return galleryPreviewRepository.findAll()
                .stream()
                .map(GalleryPreviewResponse::fromEntity)
                .toList();
    }

    @Override
    public List<GalleryPreviewResponse> getActiveGalleryPreviews() {
        return galleryPreviewRepository
                .findByActiveTrueOrderByCreatedAtDesc()
                .stream()
                .map(GalleryPreviewResponse::fromEntity)
                .toList();
    }

    @Override
    public GalleryPreviewResponse getGalleryPreviewById(Long id) {

        GalleryPreview galleryPreview = galleryPreviewRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Gallery Preview not found with ID: " + id
                ));

        return GalleryPreviewResponse.fromEntity(galleryPreview);
    }

    @Override
    public GalleryPreviewResponse updateGalleryPreview(
            Long id,
            GalleryPreviewRequest request) {

        GalleryPreview galleryPreview = galleryPreviewRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Gallery Preview not found with ID: " + id
                ));

        galleryPreview.setTitle(request.getTitle());
        galleryPreview.setImageUrl(request.getImageUrl());
        galleryPreview.setDescription(request.getDescription());

        if (request.getActive() != null) {
            galleryPreview.setActive(request.getActive());
        }

        GalleryPreview updatedGalleryPreview =
                galleryPreviewRepository.save(galleryPreview);

        return GalleryPreviewResponse.fromEntity(updatedGalleryPreview);
    }

    @Override
    public void deleteGalleryPreview(Long id) {

        GalleryPreview galleryPreview = galleryPreviewRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Gallery Preview not found with ID: " + id
                ));

        galleryPreviewRepository.delete(galleryPreview);
    }
}
