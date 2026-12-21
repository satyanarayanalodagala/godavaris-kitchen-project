package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.godavariskitchen.entity.CustomerNotification;
import com.godavariskitchen.enums.NotificationCategory;
import com.godavariskitchen.enums.NotificationChannel;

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
public class CustomerNotificationResponse {

    private Long id;
    private Long customerId;
    private NotificationCategory category;
    private NotificationChannel channel;
    private String title;
    private String message;
    private String referenceCode;
    private boolean read;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;

    public static CustomerNotificationResponse fromEntity(CustomerNotification entity) {
        return CustomerNotificationResponse.builder()
                .id(entity.getId())
                .customerId(entity.getCustomerId())
                .category(entity.getCategory())
                .channel(entity.getChannel())
                .title(entity.getTitle())
                .message(entity.getMessage())
                .referenceCode(entity.getReferenceCode())
                .read(entity.isRead())
                .readAt(entity.getReadAt())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}