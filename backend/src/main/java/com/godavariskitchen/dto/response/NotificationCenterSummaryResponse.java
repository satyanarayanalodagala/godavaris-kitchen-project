package com.godavariskitchen.dto.response;

import java.util.List;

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
public class NotificationCenterSummaryResponse {

    private Long customerId;
    private long totalCount;
    private long unreadCount;
    private NotificationPreferenceResponse preferences;
    private List<CustomerNotificationResponse> notifications;
}