package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.SavedPreferenceRequest;
import com.godavariskitchen.dto.response.SavedPreferenceResponse;

public interface SavedPreferenceService {

    // ==========================================
    // GET CUSTOMER SAVED PREFERENCES
    // ==========================================

    SavedPreferenceResponse getPreferences(
            Long customerId
    );

    // ==========================================
    // CREATE SAVED PREFERENCES
    // ==========================================

    SavedPreferenceResponse savePreferences(
            Long customerId,
            SavedPreferenceRequest request
    );

    // ==========================================
    // UPDATE SAVED PREFERENCES
    // ==========================================

    SavedPreferenceResponse updatePreferences(
            Long customerId,
            SavedPreferenceRequest request
    );

    // ==========================================
    // DELETE SAVED PREFERENCES
    // ==========================================

    void deletePreferences(
            Long customerId
    );
}