package com.godavariskitchen.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BannerRequest {

    @NotBlank(message = "Banner title is required")
    private String title;

    private String subtitle;

    @NotBlank(message = "Banner image URL is required")
    private String imageUrl;

    private String ctaText;
    private String ctaUrl;
    private Integer displayOrder;
    private Boolean active;
    private LocalDate startDate;
    private LocalDate endDate;
}