package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.SendNotificationRequest;
import com.godavariskitchen.dto.response.CustomerNotificationResponse;
import com.godavariskitchen.dto.response.NotificationCenterSummaryResponse;
import com.godavariskitchen.enums.NotificationCategory;

public interface NotificationCenterService {

    CustomerNotificationResponse dispatchNotification(SendNotificationRequest request);

    NotificationCenterSummaryResponse getNotificationCenter(Long customerId, boolean unreadOnly, NotificationCategory category);

    long getUnreadCount(Long customerId);

    CustomerNotificationResponse markAsRead(Long customerId, Long notificationId);

    int markAllAsRead(Long customerId);

    void deleteNotification(Long customerId, Long notificationId);
}