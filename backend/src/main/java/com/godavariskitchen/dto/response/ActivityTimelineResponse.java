package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.godavariskitchen.entity.ActivityTimeline;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityTimelineResponse {

    private Long id;

    private String activityType;

    private String description;

    private LocalDateTime createdAt;

    // ==========================================
    // ENTITY → RESPONSE
    // ==========================================

    public static ActivityTimelineResponse fromEntity(
            ActivityTimeline activity) {

        return ActivityTimelineResponse.builder()
                .id(activity.getId())
                .activityType(activity.getActivityType())
                .description(activity.getDescription())
                .createdAt(activity.getCreatedAt())
                .build();
    }
}