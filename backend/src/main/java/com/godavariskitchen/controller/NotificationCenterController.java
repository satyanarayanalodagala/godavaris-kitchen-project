package com.godavariskitchen.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.SendNotificationRequest;
import com.godavariskitchen.dto.response.CustomerNotificationResponse;
import com.godavariskitchen.dto.response.NotificationCenterSummaryResponse;
import com.godavariskitchen.enums.NotificationCategory;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.NotificationCenterService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationCenterController {

    private final NotificationCenterService notificationCenterService;

    // 1. Get Unified Notification Center (Inbox + Unread Badge + Preferences)
    @GetMapping
    public ResponseEntity<NotificationCenterSummaryResponse> getMyNotificationCenter(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(required = false) NotificationCategory category) {

        Long customerId = userDetails.getUser().getId();
        return ResponseEntity.ok(
                notificationCenterService.getNotificationCenter(customerId, unreadOnly, category));
    }

    // 2. Get Unread Notification Badge Count
    @GetMapping("/unread-count")
    public ResponseEntity<Object> getUnreadCount(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Long customerId = userDetails.getUser().getId();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("unreadCount", notificationCenterService.getUnreadCount(customerId));
        return ResponseEntity.ok(body);
    }

    // 3. Dispatch Preference-Aware Notification (In-App / Email / WhatsApp)
    @PostMapping("/send")
    public ResponseEntity<CustomerNotificationResponse> sendNotification(
            @Valid @RequestBody SendNotificationRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(notificationCenterService.dispatchNotification(request));
    }

    // 4. Mark Single Notification as Read
    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<CustomerNotificationResponse> markAsRead(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long notificationId) {

        Long customerId = userDetails.getUser().getId();
        return ResponseEntity.ok(
                notificationCenterService.markAsRead(customerId, notificationId));
    }

    // 5. Mark All Notifications as Read
    @PatchMapping("/read-all")
    public ResponseEntity<Object> markAllAsRead(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Long customerId = userDetails.getUser().getId();
        int updated = notificationCenterService.markAllAsRead(customerId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("markedAsRead", updated);
        body.put("message", "All unread notifications marked as read");
        return ResponseEntity.ok(body);
    }

    // 6. Delete Notification
    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Object> deleteNotification(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long notificationId) {

        Long customerId = userDetails.getUser().getId();
        notificationCenterService.deleteNotification(customerId, notificationId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", "Notification deleted successfully");
        return ResponseEntity.ok(body);
    }
}