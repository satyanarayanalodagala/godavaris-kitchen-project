package com.godavariskitchen.dto.response;

import java.time.Instant;

import com.godavariskitchen.enums.GalleryCategory;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GalleryItemResponse {

    private Long id;
    private String title;
    private String caption;
    private String imageUrl;
    private GalleryCategory category;
    private Integer displayOrder;
    private Boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}