package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.SavedPreferenceRequest;
import com.godavariskitchen.dto.response.SavedPreferenceResponse;
import com.godavariskitchen.entity.SavedPreference;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.SavedPreferenceRepository;
import com.godavariskitchen.service.SavedPreferenceService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SavedPreferenceServiceImpl
        implements SavedPreferenceService {

    private final SavedPreferenceRepository
            savedPreferenceRepository;

    // ==========================================
    // GET SAVED PREFERENCES
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public SavedPreferenceResponse getPreferences(
            Long customerId) {

        validateCustomerId(customerId);

        SavedPreference preference =
                savedPreferenceRepository
                        .findByCustomerId(customerId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Saved preferences not found for this customer"
                                ));

        return SavedPreferenceResponse
                .fromEntity(preference);
    }

    // ==========================================
    // CREATE SAVED PREFERENCES
    // ==========================================

    @Override
    @Transactional
    public SavedPreferenceResponse savePreferences(
            Long customerId,
            SavedPreferenceRequest request) {

        validateCustomerId(customerId);
        validateRequest(request);

        if (savedPreferenceRepository
                .existsByCustomerId(customerId)) {

            throw new IllegalArgumentException(
                    "Saved preferences already exist for this customer"
            );
        }

        LocalDateTime now =
                LocalDateTime.now();

        SavedPreference preference =
                SavedPreference.builder()
                        .customerId(customerId)
                        .preferenceType(
                                request.getPreferenceType()
                        )
                        .preferenceValue(
                                request.getPreferenceValue()
                        )
                        .createdAt(now)
                        .updatedAt(now)
                        .build();

        SavedPreference savedPreference =
                savedPreferenceRepository.save(
                        preference
                );

        return SavedPreferenceResponse
                .fromEntity(savedPreference);
    }

    // ==========================================
    // UPDATE SAVED PREFERENCES
    // ==========================================

    @Override
    @Transactional
    public SavedPreferenceResponse updatePreferences(
            Long customerId,
            SavedPreferenceRequest request) {

        validateCustomerId(customerId);
        validateRequest(request);

        SavedPreference preference =
                savedPreferenceRepository
                        .findByCustomerId(customerId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Saved preferences not found for this customer"
                                ));

        preference.setPreferenceType(
                request.getPreferenceType()
        );

        preference.setPreferenceValue(
                request.getPreferenceValue()
        );

        preference.setUpdatedAt(
                LocalDateTime.now()
        );

        SavedPreference updatedPreference =
                savedPreferenceRepository.save(
                        preference
                );

        return SavedPreferenceResponse
                .fromEntity(updatedPreference);
    }

    // ==========================================
    // DELETE SAVED PREFERENCES
    // ==========================================

    @Override
    @Transactional
    public void deletePreferences(
            Long customerId) {

        validateCustomerId(customerId);

        if (!savedPreferenceRepository
                .existsByCustomerId(customerId)) {

            throw new ResourceNotFoundException(
                    "Saved preferences not found for this customer"
            );
        }

        savedPreferenceRepository
                .deleteByCustomerId(customerId);
    }

    // ==========================================
    // VALIDATE CUSTOMER ID
    // ==========================================

    private void validateCustomerId(
            Long customerId) {

        if (customerId == null) {

            throw new IllegalArgumentException(
                    "Customer ID cannot be null"
            );
        }
    }

    // ==========================================
    // VALIDATE REQUEST
    // ==========================================

    private void validateRequest(
            SavedPreferenceRequest request) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Saved preference request cannot be null"
            );
        }

        if (request.getPreferenceType() == null
                || request.getPreferenceType().isBlank()) {

            throw new IllegalArgumentException(
                    "Preference type cannot be empty"
            );
        }

        if (request.getPreferenceValue() == null
                || request.getPreferenceValue().isBlank()) {

            throw new IllegalArgumentException(
                    "Preference value cannot be empty"
            );
        }
    }
}