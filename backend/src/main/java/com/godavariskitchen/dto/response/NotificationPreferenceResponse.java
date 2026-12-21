package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.godavariskitchen.entity.NotificationPreference;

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
public class NotificationPreferenceResponse {

    // ==========================================
    // ID
    // ==========================================

    private Long id;

    // ==========================================
    // CUSTOMER
    // ==========================================

    private Long customerId;

    // ==========================================
    // NOTIFICATION SETTINGS
    // ==========================================

    private boolean emailNotifications;

    private boolean orderNotifications;

    private boolean paymentNotifications;

    private boolean promotionalNotifications;

    // ==========================================
    // TIMESTAMPS
    // ==========================================

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // ==========================================
    // ENTITY → RESPONSE
    // ==========================================

    public static NotificationPreferenceResponse fromEntity(
            NotificationPreference preference) {

        return NotificationPreferenceResponse.builder()
                .id(preference.getId())
                .customerId(preference.getCustomerId())
                .emailNotifications(
                        preference.isEmailNotifications())
                .orderNotifications(
                        preference.isOrderNotifications())
                .paymentNotifications(
                        preference.isPaymentNotifications())
                .promotionalNotifications(
                        preference.isPromotionalNotifications())
                .createdAt(
                        preference.getCreatedAt())
                .updatedAt(
                        preference.getUpdatedAt())
                .build();
    }
}