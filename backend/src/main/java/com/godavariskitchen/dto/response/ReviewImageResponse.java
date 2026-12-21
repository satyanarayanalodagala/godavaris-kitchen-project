
package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ReviewImageResponse {

    private Long id;

    private Long reviewId;

    private String imageUrl;

    private LocalDateTime createdAt;
}
