package com.godavariskitchen.dto.response;

import java.time.Instant;

import com.godavariskitchen.enums.SocialPlatform;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SocialMediaResponse {

    private Long id;
    private SocialPlatform platform;
    private String handle;
    private String profileUrl;
    private Integer displayOrder;
    private Boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}