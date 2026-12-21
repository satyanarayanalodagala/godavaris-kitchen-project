package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.godavariskitchen.entity.SavedPreference;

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
public class SavedPreferenceResponse {

    private Long id;

    private Long customerId;

    private String preferenceType;

    private String preferenceValue;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ==========================================
    // ENTITY → RESPONSE
    // ==========================================

    public static SavedPreferenceResponse fromEntity(
            SavedPreference savedPreference) {

        return SavedPreferenceResponse.builder()
                .id(savedPreference.getId())
                .customerId(savedPreference.getCustomerId())
                .preferenceType(
                        savedPreference.getPreferenceType())
                .preferenceValue(
                        savedPreference.getPreferenceValue())
                .createdAt(
                        savedPreference.getCreatedAt())
                .updatedAt(
                        savedPreference.getUpdatedAt())
                .build();
    }
}