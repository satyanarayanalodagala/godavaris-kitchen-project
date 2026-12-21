
package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.ReviewReportReason;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewReportRequest {

    @NotNull(message = "Report reason is required")
    private ReviewReportReason reason;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;
}
