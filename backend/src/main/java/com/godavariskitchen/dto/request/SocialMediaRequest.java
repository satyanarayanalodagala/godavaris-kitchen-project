package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.SocialPlatform;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SocialMediaRequest {

    @NotNull(message = "Social platform is required")
    private SocialPlatform platform;

    private String handle;

    @NotBlank(message = "Profile URL is required")
    private String profileUrl;

    private Integer displayOrder;
    private Boolean active;
}