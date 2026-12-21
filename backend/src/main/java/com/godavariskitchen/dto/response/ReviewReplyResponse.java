
package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ReviewReplyResponse {

    private Long id;

    private Long menuReviewId;

    private Long restaurantReviewId;

    private String reply;

    private Long managerId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
