package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.godavariskitchen.entity.HeroBanner;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HeroBannerResponse {

    private Long id;

    private String title;

    private String subtitle;

    private String imageUrl;

    private String buttonText;

    private String buttonLink;

    private Integer displayOrder;

    private Boolean active;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ==========================================
    // ENTITY → RESPONSE DTO
    // ==========================================

    public static HeroBannerResponse fromEntity(
            HeroBanner banner) {

        return HeroBannerResponse.builder()
                .id(banner.getId())
                .title(banner.getTitle())
                .subtitle(banner.getSubtitle())
                .imageUrl(banner.getImageUrl())
                .buttonText(banner.getButtonText())
                .buttonLink(banner.getButtonLink())
                .displayOrder(banner.getDisplayOrder())
                .active(banner.getActive())
                .createdAt(banner.getCreatedAt())
                .updatedAt(banner.getUpdatedAt())
                .build();
    }
}