
package com.godavariskitchen.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ReviewLikeResponse {

    private Long reviewId;

    private Long totalLikes;

    private boolean likedByCurrentCustomer;
}
