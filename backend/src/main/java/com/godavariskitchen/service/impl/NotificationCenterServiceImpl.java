package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.SendNotificationRequest;
import com.godavariskitchen.dto.response.CustomerNotificationResponse;
import com.godavariskitchen.dto.response.NotificationCenterSummaryResponse;
import com.godavariskitchen.dto.response.NotificationPreferenceResponse;
import com.godavariskitchen.entity.CustomerNotification;
import com.godavariskitchen.entity.NotificationPreference;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.NotificationCategory;
import com.godavariskitchen.enums.NotificationChannel;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.CustomerNotificationRepository;
import com.godavariskitchen.repository.NotificationPreferenceRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.EmailService;
import com.godavariskitchen.service.NotificationCenterService;
import com.godavariskitchen.service.NotificationPreferenceService;
import com.godavariskitchen.service.WhatsAppService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationCenterServiceImpl implements NotificationCenterService {

    private final CustomerNotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final NotificationPreferenceService preferenceService;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final WhatsAppService whatsAppService;

    @Override
    @Transactional
    public CustomerNotificationResponse dispatchNotification(SendNotificationRequest request) {
        User customer = userRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with ID: " + request.getCustomerId()));

        NotificationPreference pref = preferenceRepository.findByCustomerId(customer.getId()).orElse(null);

        boolean allowedByCategory = isCategoryAllowed(pref, request.getCategory());
        boolean allowedByChannel = isChannelAllowed(pref, request.getChannel());

        if (!request.isForceSend() && (!allowedByCategory || !allowedByChannel)) {
            log.info("Notification suppressed by customer {} preferences (category={}, channel={})",
                    customer.getId(), request.getCategory(), request.getChannel());
            throw new IllegalStateException("Notification blocked by customer's notification preferences");
        }

        // Dispatch external channel if requested
        if (request.getChannel() == NotificationChannel.WHATSAPP
                && customer.getMobileNumber() != null
                && !customer.getMobileNumber().isBlank()) {
            whatsAppService.sendTextMessage(customer.getMobileNumber(), request.getTitle() + "\n\n" + request.getMessage());
        } else if (request.getChannel() == NotificationChannel.EMAIL
                && customer.getEmail() != null
                && !customer.getEmail().isBlank()) {
            if (request.getCategory() == NotificationCategory.ORDER) {
                emailService.sendOrderConfirmationEmail(
                        customer.getEmail(),
                        request.getReferenceCode() != null ? request.getReferenceCode() : "GK-ORDER",
                        null);
            } else if (request.getCategory() == NotificationCategory.RESERVATION) {
                emailService.sendReservationConfirmationEmail(
                        customer.getEmail(),
                        request.getReferenceCode() != null ? request.getReferenceCode() : "GK-RES");
            }
        }

        // Always persist into the In-App Notification Center inbox
        CustomerNotification saved = notificationRepository.save(
                CustomerNotification.builder()
                        .customerId(customer.getId())
                        .category(request.getCategory())
                        .channel(request.getChannel() != null ? request.getChannel() : NotificationChannel.IN_APP)
                        .title(request.getTitle().trim())
                        .message(request.getMessage().trim())
                        .referenceCode(request.getReferenceCode())
                        .read(false)
                        .build()
        );

        return CustomerNotificationResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public NotificationCenterSummaryResponse getNotificationCenter(
            Long customerId,
            boolean unreadOnly,
            NotificationCategory category) {

        NotificationPreferenceResponse prefResponse = preferenceService.getPreferences(customerId);

        List<CustomerNotification> items;
        if (unreadOnly) {
            items = notificationRepository.findByCustomerIdAndReadFalseOrderByCreatedAtDesc(customerId);
        } else if (category != null) {
            items = notificationRepository.findByCustomerIdAndCategoryOrderByCreatedAtDesc(customerId, category);
        } else {
            items = notificationRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        }

        long unreadCount = notificationRepository.countByCustomerIdAndReadFalse(customerId);

        return NotificationCenterSummaryResponse.builder()
                .customerId(customerId)
                .totalCount(items.size())
                .unreadCount(unreadCount)
                .preferences(prefResponse)
                .notifications(items.stream()
                        .map(CustomerNotificationResponse::fromEntity)
                        .collect(Collectors.toList()))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount(Long customerId) {
        return notificationRepository.countByCustomerIdAndReadFalse(customerId);
    }

    @Override
    @Transactional
    public CustomerNotificationResponse markAsRead(Long customerId, Long notificationId) {
        CustomerNotification notification = notificationRepository.findByIdAndCustomerId(notificationId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with ID: " + notificationId));

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
            notification = notificationRepository.save(notification);
        }

        return CustomerNotificationResponse.fromEntity(notification);
    }

    @Override
    @Transactional
    public int markAllAsRead(Long customerId) {
        return notificationRepository.markAllAsReadByCustomerId(customerId, LocalDateTime.now());
    }

    @Override
    @Transactional
    public void deleteNotification(Long customerId, Long notificationId) {
        CustomerNotification notification = notificationRepository.findByIdAndCustomerId(notificationId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with ID: " + notificationId));
        notificationRepository.delete(notification);
    }

    private boolean isCategoryAllowed(NotificationPreference pref, NotificationCategory category) {
        if (pref == null || category == null) {
            return true;
        }
        return switch (category) {
            case ORDER, DELIVERY -> pref.isOrderNotifications();
            case PAYMENT -> pref.isPaymentNotifications();
            case PROMOTION -> pref.isPromotionalNotifications();
            case ACCOUNT, RESERVATION, SYSTEM -> true;
        };
    }

    private boolean isChannelAllowed(NotificationPreference pref, NotificationChannel channel) {
        if (pref == null || channel == null) {
            return true;
        }
        if (channel == NotificationChannel.EMAIL) {
            return pref.isEmailNotifications();
        }
        return true;
    }
}