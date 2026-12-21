
package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.NotificationPreferenceRequest;
import com.godavariskitchen.dto.response.NotificationPreferenceResponse;
import com.godavariskitchen.entity.NotificationPreference;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.NotificationPreferenceRepository;
import com.godavariskitchen.service.NotificationPreferenceService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationPreferenceServiceImpl
        implements NotificationPreferenceService {

    private final NotificationPreferenceRepository
            notificationPreferenceRepository;

    // ==========================================
    // DEFAULT VALUES
    // ==========================================

    private static final boolean DEFAULT_EMAIL_NOTIFICATIONS = true;

    private static final boolean DEFAULT_ORDER_NOTIFICATIONS = true;

    private static final boolean DEFAULT_PAYMENT_NOTIFICATIONS = true;

    private static final boolean DEFAULT_PROMOTIONAL_NOTIFICATIONS = false;

    // ==========================================
    // GET CUSTOMER PREFERENCES
    // ==========================================

    @Override
    @Transactional
    public NotificationPreferenceResponse getPreferences(
            Long customerId) {

        if (customerId == null) {
            throw new IllegalArgumentException(
                    "Customer ID cannot be null"
            );
        }

        NotificationPreference preference =
                notificationPreferenceRepository
                        .findByCustomerId(customerId)
                        .orElseGet(() ->
                                createDefaultPreferences(customerId)
                        );

        return NotificationPreferenceResponse
                .fromEntity(preference);
    }

    // ==========================================
    // CREATE / SAVE PREFERENCES
    // ==========================================

    @Override
    @Transactional
    public NotificationPreferenceResponse savePreferences(
            Long customerId,
            NotificationPreferenceRequest request) {

        if (customerId == null) {
            throw new IllegalArgumentException(
                    "Customer ID cannot be null"
            );
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Notification preference request cannot be null"
            );
        }

        if (notificationPreferenceRepository
                .existsByCustomerId(customerId)) {

            throw new IllegalArgumentException(
                    "Notification preferences already exist for this customer"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        NotificationPreference preference =
                NotificationPreference.builder()
                        .customerId(customerId)
                        .emailNotifications(
                                request.getEmailNotifications() != null
                                        ? request.getEmailNotifications()
                                        : DEFAULT_EMAIL_NOTIFICATIONS
                        )
                        .orderNotifications(
                                request.getOrderNotifications() != null
                                        ? request.getOrderNotifications()
                                        : DEFAULT_ORDER_NOTIFICATIONS
                        )
                        .paymentNotifications(
                                request.getPaymentNotifications() != null
                                        ? request.getPaymentNotifications()
                                        : DEFAULT_PAYMENT_NOTIFICATIONS
                        )
                        .promotionalNotifications(
                                request.getPromotionalNotifications() != null
                                        ? request.getPromotionalNotifications()
                                        : DEFAULT_PROMOTIONAL_NOTIFICATIONS
                        )
                        .createdAt(now)
                        .updatedAt(now)
                        .build();

        NotificationPreference savedPreference =
                notificationPreferenceRepository.save(
                        preference
                );

        return NotificationPreferenceResponse
                .fromEntity(savedPreference);
    }

    // ==========================================
    // UPDATE PREFERENCES
    // ==========================================

    @Override
    @Transactional
    public NotificationPreferenceResponse updatePreferences(
            Long customerId,
            NotificationPreferenceRequest request) {

        if (customerId == null) {
            throw new IllegalArgumentException(
                    "Customer ID cannot be null"
            );
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Notification preference request cannot be null"
            );
        }

        NotificationPreference preference =
                notificationPreferenceRepository
                        .findByCustomerId(customerId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Notification preferences not found for this customer"
                                ));

        // ==========================================
        // UPDATE ONLY PROVIDED FIELDS
        // ==========================================

        if (request.getEmailNotifications() != null) {
            preference.setEmailNotifications(
                    request.getEmailNotifications()
            );
        }

        if (request.getOrderNotifications() != null) {
            preference.setOrderNotifications(
                    request.getOrderNotifications()
            );
        }

        if (request.getPaymentNotifications() != null) {
            preference.setPaymentNotifications(
                    request.getPaymentNotifications()
            );
        }

        if (request.getPromotionalNotifications() != null) {
            preference.setPromotionalNotifications(
                    request.getPromotionalNotifications()
            );
        }

        preference.setUpdatedAt(
                LocalDateTime.now()
        );

        NotificationPreference updatedPreference =
                notificationPreferenceRepository.save(
                        preference
                );

        return NotificationPreferenceResponse
                .fromEntity(updatedPreference);
    }

    // ==========================================
    // RESET PREFERENCES
    // ==========================================

    @Override
    @Transactional
    public NotificationPreferenceResponse resetPreferences(
            Long customerId) {

        if (customerId == null) {
            throw new IllegalArgumentException(
                    "Customer ID cannot be null"
            );
        }

        NotificationPreference preference =
                notificationPreferenceRepository
                        .findByCustomerId(customerId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Notification preferences not found for this customer"
                                ));

        preference.setEmailNotifications(
                DEFAULT_EMAIL_NOTIFICATIONS
        );

        preference.setOrderNotifications(
                DEFAULT_ORDER_NOTIFICATIONS
        );

        preference.setPaymentNotifications(
                DEFAULT_PAYMENT_NOTIFICATIONS
        );

        preference.setPromotionalNotifications(
                DEFAULT_PROMOTIONAL_NOTIFICATIONS
        );

        preference.setUpdatedAt(
                LocalDateTime.now()
        );

        NotificationPreference resetPreference =
                notificationPreferenceRepository.save(
                        preference
                );

        return NotificationPreferenceResponse
                .fromEntity(resetPreference);
    }

    // ==========================================
    // CREATE DEFAULT PREFERENCES
    // ==========================================

    private NotificationPreference createDefaultPreferences(
            Long customerId) {

        LocalDateTime now = LocalDateTime.now();

        NotificationPreference preference =
                NotificationPreference.builder()
                        .customerId(customerId)
                        .emailNotifications(
                                DEFAULT_EMAIL_NOTIFICATIONS
                        )
                        .orderNotifications(
                                DEFAULT_ORDER_NOTIFICATIONS
                        )
                        .paymentNotifications(
                                DEFAULT_PAYMENT_NOTIFICATIONS
                        )
                        .promotionalNotifications(
                                DEFAULT_PROMOTIONAL_NOTIFICATIONS
                        )
                        .createdAt(now)
                        .updatedAt(now)
                        .build();

        return notificationPreferenceRepository.save(
                preference
        );
    }
}

