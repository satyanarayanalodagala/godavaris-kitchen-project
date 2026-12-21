package com.godavariskitchen.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HeroBannerRequest {

    // ==========================================
    // BANNER CONTENT
    // ==========================================

    private String title;

    private String subtitle;

    // ==========================================
    // BANNER IMAGE
    // ==========================================

    private String imageUrl;

    // ==========================================
    // CALL TO ACTION
    // ==========================================

    private String buttonText;

    private String buttonLink;

    // ==========================================
    // DISPLAY MANAGEMENT
    // ==========================================

    private Integer displayOrder;

    private Boolean active;
}