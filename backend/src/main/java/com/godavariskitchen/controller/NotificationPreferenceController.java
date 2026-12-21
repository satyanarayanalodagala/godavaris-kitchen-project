package com.godavariskitchen.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.NotificationPreferenceRequest;
import com.godavariskitchen.dto.response.NotificationPreferenceResponse;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.NotificationPreferenceService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/notification-preferences")
@RequiredArgsConstructor
public class NotificationPreferenceController {

    private final NotificationPreferenceService
            notificationPreferenceService;

    // ==========================================
    // GET NOTIFICATION PREFERENCES
    // ==========================================

    @GetMapping
    public ResponseEntity<NotificationPreferenceResponse>
            getPreferences(
                    Authentication authentication) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        NotificationPreferenceResponse response =
                notificationPreferenceService
                        .getPreferences(customerId);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CREATE NOTIFICATION PREFERENCES
    // ==========================================

    @PostMapping
    public ResponseEntity<NotificationPreferenceResponse>
            savePreferences(
                    Authentication authentication,
                    @RequestBody
                    NotificationPreferenceRequest request) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        NotificationPreferenceResponse response =
                notificationPreferenceService
                        .savePreferences(
                                customerId,
                                request
                        );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // UPDATE NOTIFICATION PREFERENCES
    // ==========================================

    @PutMapping
    public ResponseEntity<NotificationPreferenceResponse>
            updatePreferences(
                    Authentication authentication,
                    @RequestBody
                    NotificationPreferenceRequest request) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        NotificationPreferenceResponse response =
                notificationPreferenceService
                        .updatePreferences(
                                customerId,
                                request
                        );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // RESET NOTIFICATION PREFERENCES
    // ==========================================

    @PostMapping("/reset")
    public ResponseEntity<NotificationPreferenceResponse>
            resetPreferences(
                    Authentication authentication) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        NotificationPreferenceResponse response =
                notificationPreferenceService
                        .resetPreferences(customerId);

        return ResponseEntity.ok(response);
    }
}