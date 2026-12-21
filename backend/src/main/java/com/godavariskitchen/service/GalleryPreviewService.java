
package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.GalleryPreviewRequest;
import com.godavariskitchen.dto.response.GalleryPreviewResponse;

import java.util.List;

public interface GalleryPreviewService {

    GalleryPreviewResponse createGalleryPreview(
            GalleryPreviewRequest request);

    List<GalleryPreviewResponse> getAllGalleryPreviews();

    List<GalleryPreviewResponse> getActiveGalleryPreviews();

    GalleryPreviewResponse getGalleryPreviewById(Long id);

    GalleryPreviewResponse updateGalleryPreview(
            Long id,
            GalleryPreviewRequest request);

    void deleteGalleryPreview(Long id);
}
