package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.TargetAudience;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAnnouncementResponse {
    private Long id;
    private String title;
    private String message;
    private TargetAudience targetAudience;
    private boolean active;
    private LocalDateTime validFrom;
    private LocalDateTime validUntil;
    private String createdBy;
    private LocalDateTime createdAt;
}