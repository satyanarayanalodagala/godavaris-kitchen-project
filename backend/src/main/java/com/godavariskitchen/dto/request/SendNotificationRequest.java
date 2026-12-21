package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.NotificationCategory;
import com.godavariskitchen.enums.NotificationChannel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class SendNotificationRequest {

    @NotNull(message = "Customer ID is required")
    private Long customerId;

    @NotNull(message = "Notification category is required")
    private NotificationCategory category;

    @Builder.Default
    private NotificationChannel channel = NotificationChannel.IN_APP;

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Message is required")
    private String message;

    private String referenceCode;

    @Builder.Default
    private boolean forceSend = false;
}