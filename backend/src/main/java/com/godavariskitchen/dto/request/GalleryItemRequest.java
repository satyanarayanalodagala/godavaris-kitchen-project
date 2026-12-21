package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.GalleryCategory;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GalleryItemRequest {

    @NotBlank(message = "Gallery title is required")
    private String title;

    private String caption;

    @NotBlank(message = "Gallery image URL is required")
    private String imageUrl;

    private GalleryCategory category;
    private Integer displayOrder;
    private Boolean active;
}