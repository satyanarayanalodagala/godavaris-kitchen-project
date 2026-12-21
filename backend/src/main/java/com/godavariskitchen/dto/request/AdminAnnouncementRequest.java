package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.TargetAudience;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminAnnouncementRequest {

    @NotBlank(message = "Announcement title is required")
    @Size(max = 150)
    private String title;

    @NotBlank(message = "Announcement message is required")
    @Size(max = 1000)
    private String message;

    @NotNull(message = "Target audience is required")
    private TargetAudience targetAudience;

    @Builder.Default
    private Boolean active = true;

    private LocalDateTime validFrom;

    private LocalDateTime validUntil;
}