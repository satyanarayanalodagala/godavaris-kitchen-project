package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.NotificationChannel;
import com.godavariskitchen.enums.TargetAudience;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminNotificationRequest {

    @NotBlank(message = "Notification subject is required")
    @Size(max = 150)
    private String subject;

    @NotBlank(message = "Notification body is required")
    @Size(max = 1000)
    private String body;

    @NotNull(message = "Notification channel is required")
    private NotificationChannel channel;

    @NotNull(message = "Recipient group is required")
    private TargetAudience recipientGroup;
}