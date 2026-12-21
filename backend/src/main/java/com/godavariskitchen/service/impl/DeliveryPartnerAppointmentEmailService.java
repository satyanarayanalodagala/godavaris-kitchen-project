package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.HtmlUtils;

import com.godavariskitchen.dto.response.AdminUserResponse;
import com.godavariskitchen.entity.PasswordResetToken;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.repository.PasswordResetTokenRepository;
import com.godavariskitchen.repository.UserRepository;

import jakarta.mail.internet.MimeMessage;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeliveryPartnerAppointmentEmailService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    DeliveryPartnerAppointmentEmailService.class
            );

    private final JavaMailSender mailSender;

    private final UserRepository userRepository;

    private final PasswordResetTokenRepository
            passwordResetTokenRepository;

    private final PlatformTransactionManager
            transactionManager;

    @Value("${app.mail.from}")
    private String fromEmail;

    @Value("${app.password-reset-url}")
    private String passwordResetUrl;

    @Value("${app.staff-login-url:http://localhost:4200/portal/login}")
    private String staffLoginUrl;

    @Value("${email.enabled:true}")
    private boolean emailEnabled;

    // ==========================================
    // SEND DELIVERY PARTNER APPOINTMENT EMAIL
    // ==========================================

    public boolean sendAppointmentEmail(
            AdminUserResponse partner
    ) {

        if (!emailEnabled || partner == null) {
            return false;
        }

        try {

            if (!partner.isActive()) {
                return false;
            }

            if (!"DELIVERY_PARTNER".equalsIgnoreCase(
                    partner.getRole()
            ) && !"DELIVERY".equalsIgnoreCase(
                    partner.getRole()
            )) {
                return false;
            }

            // ==========================================
            // GENERATE SECURE PASSWORD SETUP TOKEN
            // ==========================================

            TransactionTemplate transaction =
                    new TransactionTemplate(
                            transactionManager
                    );

            String token = transaction.execute(status -> {

                User user = userRepository
                        .findById(partner.getId())
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Delivery partner not found"
                                )
                        );

                if (!Boolean.TRUE.equals(user.getActive())) {

                    throw new IllegalArgumentException(
                            "Delivery partner account is inactive"
                    );
                }

                String role = user.getRole().name();

                if (!"DELIVERY_PARTNER".equals(role)
                        && !"DELIVERY".equals(role)) {

                    throw new IllegalArgumentException(
                            "Invalid delivery partner role"
                    );
                }

                if (!user.getEmail().equalsIgnoreCase(
                        partner.getEmail()
                )) {

                    throw new IllegalArgumentException(
                            "Delivery partner email has changed"
                    );
                }

                LocalDateTime now =
                        LocalDateTime.now();

                PasswordResetToken resetToken =
                        passwordResetTokenRepository
                                .findByUser(user)
                                .orElseGet(
                                        PasswordResetToken::new
                                );

                String generatedToken =
                        UUID.randomUUID().toString();

                resetToken.setUser(user);

                resetToken.setToken(generatedToken);

                resetToken.setCreatedAt(now);

                resetToken.setExpiresAt(
                        now.plusHours(1)
                );

                resetToken.setUsed(false);

                passwordResetTokenRepository.save(
                        resetToken
                );

                return generatedToken;

            });

            if (token == null) {
                return false;
            }

            // ==========================================
            // PREPARE EMAIL DETAILS
            // STAFF PORTAL REDIRECTION
            // ==========================================

            String setupLink =
                    passwordResetUrl
                            + "?token="
                            + token
                            + "&portal=staff";

            String partnerName =
                    HtmlUtils.htmlEscape(
                            partner.getFullName()
                    );

            String partnerEmail =
                    HtmlUtils.htmlEscape(
                            partner.getEmail()
                    );

            String appointmentDate =
                    (
                        partner.getCreatedAt() == null
                            ? LocalDateTime.now()
                            : partner.getCreatedAt()
                    ).format(
                            DateTimeFormatter.ofPattern(
                                    "dd MMM yyyy"
                            )
                    );

            String subject =
                    "Congratulations! Your Delivery Partner "
                    + "Appointment - Godavari's Kitchen";

            // ==========================================
            // HTML EMAIL TEMPLATE
            // ==========================================

            String body = """

                    <!DOCTYPE html>
                    <html>

                    <body style="
                        margin:0;
                        padding:24px;
                        background:#f5efe1;
                        font-family:Arial,sans-serif;
                        color:#123b2b;
                    ">

                    <div style="
                        max-width:650px;
                        margin:auto;
                        background:#fffaf2;
                        border-radius:16px;
                        overflow:hidden;
                        border:1px solid #e4dccc;
                    ">

                    <div style="
                        background:#083e2c;
                        color:#f5d78e;
                        padding:30px;
                        text-align:center;
                    ">

                    <h1 style="
                        margin:0;
                        font-family:Georgia,serif;
                    ">
                        Godavari's Kitchen
                    </h1>

                    <p style="font-style:italic;">
                        Authentic Flavors.
                        Delivered with Love.
                    </p>

                    </div>

                    <div style="padding:30px;">

                    <h2 style="color:#083e2c;">
                        Congratulations!
                    </h2>

                    <p>
                        Dear <strong>%s</strong>,
                    </p>

                    <p style="line-height:1.7;">
                        We are delighted to inform you
                        that you have been appointed as a
                        <strong>Delivery Partner</strong>
                        at Godavari's Kitchen.
                    </p>

                    <p>
                        Your delivery partner account
                        has been successfully created
                        by our administrator.
                    </p>

                    <table style="
                        width:100%%;
                        border-collapse:collapse;
                        background:#f5efe1;
                        margin:20px 0;
                    ">

                    <tr>
                        <td style="padding:12px;">
                            Account ID
                        </td>

                        <td style="padding:12px;">
                            <strong>#%s</strong>
                        </td>
                    </tr>

                    <tr>
                        <td style="padding:12px;">
                            Full Name
                        </td>

                        <td style="padding:12px;">
                            <strong>%s</strong>
                        </td>
                    </tr>

                    <tr>
                        <td style="padding:12px;">
                            Login Email
                        </td>

                        <td style="padding:12px;">
                            <strong>%s</strong>
                        </td>
                    </tr>

                    <tr>
                        <td style="padding:12px;">
                            Designation
                        </td>

                        <td style="padding:12px;">
                            <strong>Delivery Partner</strong>
                        </td>
                    </tr>

                    <tr>
                        <td style="padding:12px;">
                            Appointment Date
                        </td>

                        <td style="padding:12px;">
                            <strong>%s</strong>
                        </td>
                    </tr>

                    <tr>
                        <td style="padding:12px;">
                            Account Status
                        </td>

                        <td style="
                            padding:12px;
                            color:#197343;
                        ">
                            <strong>Active</strong>
                        </td>
                    </tr>

                    </table>

                    <h3>
                        Activate your login credentials
                    </h3>

                    <p>
                        Set your personal password using
                        the secure button below.
                    </p>

                    <div style="
                        text-align:center;
                        margin:25px 0;
                    ">

                    <a href="%s" style="
                        display:inline-block;
                        padding:15px 24px;
                        background:#083e2c;
                        color:#ffffff;
                        text-decoration:none;
                        border-radius:8px;
                    ">
                        Set Your Password
                    </a>

                    </div>

                    <p style="
                        color:#805b18;
                        font-size:13px;
                    ">
                        This password setup link expires
                        in 1 hour and can only be used once.
                    </p>

                    <p>
                        After setting your password,
                        use your registered email
                        to access the staff portal.
                    </p>

                    <div style="
                        text-align:center;
                        margin:25px 0;
                    ">

                    <a href="%s" style="
                        display:inline-block;
                        background:#f3d58b;
                        color:#083e2c;
                        padding:14px 24px;
                        text-decoration:none;
                        border-radius:8px;
                        font-weight:bold;
                    ">
                        Login to Staff Portal
                    </a>

                    </div>

                    <h3>Your delivery responsibilities</h3>

                    <ul style="line-height:1.8;">
                        <li>Manage assigned delivery orders.</li>
                        <li>Accept and complete deliveries.</li>
                        <li>Update delivery status.</li>
                        <li>Manage your availability.</li>
                        <li>Maintain professional customer service.</li>
                    </ul>

                    <p>
                        If you did not expect this appointment,
                        please contact the administrator.
                    </p>

                    <p>
                        Welcome to the Godavari's Kitchen team!
                    </p>

                    <p>
                        Regards,<br>

                        <strong>
                            Godavari's Kitchen Administration
                        </strong>
                    </p>

                    </div>

                    <div style="
                        background:#083e2c;
                        color:#f5d78e;
                        padding:18px;
                        text-align:center;
                        font-size:12px;
                    ">
                        Godavari's Kitchen |
                        Delivery Partner Notification
                    </div>

                    </div>

                    </body>

                    </html>

                    """.formatted(

                            partnerName,

                            partner.getId(),

                            partnerName,

                            partnerEmail,

                            appointmentDate,

                            HtmlUtils.htmlEscape(
                                    setupLink
                            ),

                            HtmlUtils.htmlEscape(
                                    staffLoginUrl
                            )
                    );

            // ==========================================
            // SEND EMAIL
            // ==========================================

            MimeMessage message =
                    mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            false,
                            "UTF-8"
                    );

            helper.setFrom(fromEmail);

            helper.setTo(partner.getEmail());

            helper.setSubject(subject);

            helper.setText(body, true);

            mailSender.send(message);

            log.info(
                    "Delivery partner appointment email sent. "
                    + "Account ID: {}",
                    partner.getId()
            );

            return true;

        } catch (Exception exception) {

            log.error(
                    "Delivery partner appointment email failed. "
                    + "Account ID: {}",
                    partner.getId(),
                    exception
            );

            return false;
        }
    }
}