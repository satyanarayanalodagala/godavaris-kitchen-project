
package com.godavariskitchen.dto.response;

import com.godavariskitchen.entity.GalleryPreview;

import java.time.LocalDateTime;

public class GalleryPreviewResponse {

    private Long id;
    private String title;
    private String imageUrl;
    private String description;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public GalleryPreviewResponse() {
    }

    public static GalleryPreviewResponse fromEntity(
            GalleryPreview entity) {

        GalleryPreviewResponse response =
                new GalleryPreviewResponse();

        response.setId(entity.getId());
        response.setTitle(entity.getTitle());
        response.setImageUrl(entity.getImageUrl());
        response.setDescription(entity.getDescription());
        response.setActive(entity.getActive());
        response.setCreatedAt(entity.getCreatedAt());
        response.setUpdatedAt(entity.getUpdatedAt());

        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
