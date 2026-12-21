package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.NotificationPreferenceRequest;
import com.godavariskitchen.dto.response.NotificationPreferenceResponse;

public interface NotificationPreferenceService {

    // ==========================================
    // GET CUSTOMER NOTIFICATION PREFERENCES
    // ==========================================

    NotificationPreferenceResponse getPreferences(
            Long customerId
    );

    // ==========================================
    // CREATE / UPDATE NOTIFICATION PREFERENCES
    // ==========================================

    NotificationPreferenceResponse savePreferences(
            Long customerId,
            NotificationPreferenceRequest request
    );

    // ==========================================
    // UPDATE NOTIFICATION PREFERENCES
    // ==========================================

    NotificationPreferenceResponse updatePreferences(
            Long customerId,
            NotificationPreferenceRequest request
    );

    // ==========================================
    // RESET TO DEFAULT PREFERENCES
    // ==========================================

    NotificationPreferenceResponse resetPreferences(
            Long customerId
    );
}