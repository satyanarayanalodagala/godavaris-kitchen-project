
package com.godavariskitchen.service;

import java.math.BigDecimal;

public interface EmailService {

    // ==========================================
    // 1. REGISTRATION VERIFICATION
    // Feature #244
    // ==========================================

    void sendVerificationEmail(
            String to,
            String verificationLink
    );

    // ==========================================
    // 2. WELCOME EMAIL
    // Feature #245
    // ==========================================

    void sendWelcomeEmail(String to);

    // ==========================================
    // 3. FORGOT PASSWORD
    // Feature #246
    // ==========================================

    void sendPasswordResetEmail(
            String to,
            String resetLink
    );

    // ==========================================
    // 4. PASSWORD RESET CONFIRMATION
    // Feature #247
    // ==========================================

    void sendPasswordResetConfirmationEmail(String to);

    // ==========================================
    // 5. RESERVATION CONFIRMATION
    // Feature #248
    // ==========================================

    void sendReservationConfirmationEmail(
            String to,
            String reservationId
    );

    // ==========================================
    // 6. ORDER CONFIRMATION
    // Feature #249
    // ==========================================

    void sendOrderConfirmationEmail(
            String to,
            String orderNumber,
            BigDecimal totalAmount
    );

    // ==========================================
    // 7. INVOICE EMAIL
    // Feature #250
    // ==========================================

    void sendInvoiceEmail(
            String to,
            String invoiceNumber,
            BigDecimal totalAmount
    );
}
