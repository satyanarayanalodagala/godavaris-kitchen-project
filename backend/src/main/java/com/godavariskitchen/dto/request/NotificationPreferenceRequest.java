package com.godavariskitchen.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NotificationPreferenceRequest {

    // ==========================================
    // EMAIL NOTIFICATIONS
    // ==========================================

    private Boolean emailNotifications;

    // ==========================================
    // ORDER NOTIFICATIONS
    // ==========================================

    private Boolean orderNotifications;

    // ==========================================
    // PAYMENT NOTIFICATIONS
    // ==========================================

    private Boolean paymentNotifications;

    // ==========================================
    // PROMOTIONAL NOTIFICATIONS
    // ==========================================

    private Boolean promotionalNotifications;
}