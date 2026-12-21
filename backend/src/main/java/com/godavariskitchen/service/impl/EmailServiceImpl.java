
package com.godavariskitchen.service.impl;

import java.math.BigDecimal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.godavariskitchen.service.EmailService;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log =
            LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromEmail;

    public EmailServiceImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendVerificationEmail(String to, String verificationLink) {

        String subject = "Verify your Godavari's Kitchen account";

        String body =
                "<html><body>"
                + "<h2>Welcome to Godavari's Kitchen!</h2>"
                + "<p>Please verify your email address using the link below:</p>"
                + "<p><a href=\"" + verificationLink + "\">Verify Email</a></p>"
                + "<p>This link will expire in 24 hours.</p>"
                + "<p>If you did not create this account, please ignore this email.</p>"
                + "<br><p>Regards,<br>Godavari's Kitchen</p>"
                + "</body></html>";

        sendHtmlEmail(to, subject, body);
    }

    @Override
    public void sendWelcomeEmail(String to) {

        String subject = "Welcome to Godavari's Kitchen!";

        String body =
                "<html><body>"
                + "<h2>Welcome to Godavari's Kitchen!</h2>"
                + "<p>Your account has been successfully verified.</p>"
                + "<p>We're delighted to have you with us.</p>"
                + "<p>Thank you for joining us!</p>"
                + "<br><p>Regards,<br>Godavari's Kitchen</p>"
                + "</body></html>";

        sendHtmlEmail(to, subject, body);
    }

    @Override
    public void sendPasswordResetEmail(String to, String resetLink) {

        String subject = "Reset your Godavari's Kitchen password";

        String body =
                "<html><body>"
                + "<h2>Password Reset Request</h2>"
                + "<p>We received a request to reset your password.</p>"
                + "<p><a href=\"" + resetLink + "\">Reset Password</a></p>"
                + "<p>This link will expire in 1 hour.</p>"
                + "<p>If you did not request this, please ignore this email.</p>"
                + "<br><p>Regards,<br>Godavari's Kitchen</p>"
                + "</body></html>";

        sendHtmlEmail(to, subject, body);
    }

    @Override
    public void sendPasswordResetConfirmationEmail(String to) {

        String subject = "Your Godavari's Kitchen password was changed";

        String body =
                "<html><body>"
                + "<h2>Password Changed Successfully</h2>"
                + "<p>Your account password has been changed.</p>"
                + "<p>If you did not make this change, contact support.</p>"
                + "<br><p>Regards,<br>Godavari's Kitchen</p>"
                + "</body></html>";

        sendHtmlEmail(to, subject, body);
    }

    @Override
    public void sendReservationConfirmationEmail(
            String to, String reservationId) {

        String subject =
                "Reservation Confirmation - Godavari's Kitchen";

        String body =
                "<html><body>"
                + "<h2>Reservation Received!</h2>"
                + "<p>Thank you for choosing Godavari's Kitchen.</p>"
                + "<p><strong>Reservation ID:</strong> "
                + reservationId + "</p>"
                + "<p>Your reservation is pending confirmation.</p>"
                + "<br><p>Regards,<br>Godavari's Kitchen</p>"
                + "</body></html>";

        sendHtmlEmail(to, subject, body);
    }
    public void testEmail(String to) {
        sendHtmlEmail(
            to,
            "Godavari's Kitchen SMTP Test",
            "<h2>SMTP Test Successful!</h2>"
            + "<p>Your Gmail SMTP integration is working.</p>"
        );
    }
    @Override
    public void sendOrderConfirmationEmail(
            String to,
            String orderNumber,
            BigDecimal totalAmount) {

        String subject =
                "Order Confirmation - Godavari's Kitchen";

        String body =
                "<html><body>"
                + "<h2>Thank you for your order!</h2>"
                + "<p>Your order has been placed.</p>"
                + "<p><strong>Order Number:</strong> "
                + orderNumber + "</p>"
                + "<p><strong>Total Amount:</strong> ₹"
                + totalAmount + "</p>"
                + "<br><p>Regards,<br>Godavari's Kitchen</p>"
                + "</body></html>";

        sendHtmlEmail(to, subject, body);
    }

    @Override
    public void sendInvoiceEmail(
            String to,
            String invoiceNumber,
            BigDecimal totalAmount) {

        String subject = "Your Invoice - Godavari's Kitchen";

        String body =
                "<html><body>"
                + "<h2>Your Invoice is Ready!</h2>"
                + "<p>Thank you for choosing Godavari's Kitchen.</p>"
                + "<p><strong>Invoice Number:</strong> "
                + invoiceNumber + "</p>"
                + "<p><strong>Total Amount:</strong> ₹"
                + totalAmount + "</p>"
                + "<br><p>Regards,<br>Godavari's Kitchen</p>"
                + "</body></html>";

        sendHtmlEmail(to, subject, body);
    }

    private void sendHtmlEmail(
            String to,
            String subject,
            String body) {

        try {

            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(message, false, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true);

            mailSender.send(message);

            log.info("Email sent successfully to {}", to);

        } catch (MessagingException | MailException exception) {

            log.error(
                    "Email sending failed for recipient {}",
                    to,
                    exception
            );

            throw new RuntimeException(
                    "Failed to send email. Please check SMTP configuration.",
                    exception
            );
        }
    }
}
