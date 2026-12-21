package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.NotificationChannel;
import com.godavariskitchen.enums.TargetAudience;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminNotificationResponse {
    private Long id;
    private String subject;
    private String body;
    private NotificationChannel channel;
    private TargetAudience recipientGroup;
    private Integer recipientCount;
    private String deliveryStatus;
    private String sentBy;
    private LocalDateTime sentAt;
}