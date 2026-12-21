
package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.godavariskitchen.enums.ReviewReportReason;
import com.godavariskitchen.enums.ReviewReportStatus;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ReviewReportResponse {

    private Long id;

    private Long menuReviewId;

    private Long restaurantReviewId;

    private Long reporterId;

    private ReviewReportReason reason;

    private String description;

    private ReviewReportStatus status;

    private Long reviewedBy;

    private LocalDateTime reviewedAt;

    private LocalDateTime createdAt;
}
