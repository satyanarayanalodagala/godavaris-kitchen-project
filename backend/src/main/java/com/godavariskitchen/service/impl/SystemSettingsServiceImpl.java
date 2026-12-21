package com.godavariskitchen.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.ApplicationConfigRequest;
import com.godavariskitchen.dto.request.CancellationPolicyRequest;
import com.godavariskitchen.dto.request.DeliveryAdvanceRequest;
import com.godavariskitchen.dto.request.DeliveryChargesRequest;
import com.godavariskitchen.dto.request.DeliveryRadiusRequest;
import com.godavariskitchen.dto.request.GeneralSettingsRequest;
import com.godavariskitchen.dto.request.GoogleMapsConfigRequest;
import com.godavariskitchen.dto.request.MaxReservationsRequest;
import com.godavariskitchen.dto.request.MessageTemplateRequest;
import com.godavariskitchen.dto.request.NotificationSettingsRequest;
import com.godavariskitchen.dto.request.RazorpayConfigRequest;
import com.godavariskitchen.dto.request.RefundPolicyRequest;
import com.godavariskitchen.dto.request.ReservationAdvanceRequest;
import com.godavariskitchen.dto.request.TaxSettingsRequest;
import com.godavariskitchen.dto.request.ThemeSettingsRequest;
import com.godavariskitchen.dto.response.MessageTemplateResponse;
import com.godavariskitchen.dto.response.PublicSettingsResponse;
import com.godavariskitchen.dto.response.SystemSettingsResponse;
import com.godavariskitchen.entity.MessageTemplate;
import com.godavariskitchen.entity.SystemSettingsConfig;
import com.godavariskitchen.enums.PaymentGatewayMode;
import com.godavariskitchen.enums.RefundProcessingMode;
import com.godavariskitchen.enums.TemplateChannel;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.MessageTemplateRepository;
import com.godavariskitchen.repository.SystemSettingsConfigRepository;
import com.godavariskitchen.service.SystemSettingsService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class SystemSettingsServiceImpl implements SystemSettingsService {

    private final SystemSettingsConfigRepository settingsRepository;
    private final MessageTemplateRepository templateRepository;

    // ==========================================
    // DEFAULT SYSTEM SETTINGS
    // ==========================================

    private SystemSettingsConfig buildDefaultSettings() {

        return SystemSettingsConfig.builder()

                // #289 & #290
                // 50% advance for reservation food pre-booking
                .reservationAdvancePercentage(new BigDecimal("50.00"))
                .deliveryAdvancePercentage(new BigDecimal("0.00"))

                // #291 — GST AND TAX SETTINGS
                .cgstPercentage(new BigDecimal("2.50"))
                .sgstPercentage(new BigDecimal("2.50"))
                .serviceChargePercentage(new BigDecimal("0.00"))
                .packagingTaxPercentage(new BigDecimal("0.00"))

                // #292 — DELIVERY CHARGES
                .baseDeliveryCharge(new BigDecimal("40.00"))
                .perKmDeliveryCharge(new BigDecimal("10.00"))
                .freeDeliveryAboveAmount(new BigDecimal("599.00"))

                // #293 — DELIVERY RADIUS
                .maxDeliveryRadiusKm(new BigDecimal("12.00"))
                .originLatitude(16.3067)
                .originLongitude(80.4365)

                // #294 — CANCELLATION POLICY
                .cancellationAllowed(Boolean.TRUE)
                .cancellationCutoffMinutes(30)
                .cancellationFeePercentage(new BigDecimal("0.00"))
                .cancellationPolicyText(
                        "Orders and reservations can be cancelled free of charge up to 30 minutes prior."
                )

                // #295 — REFUND POLICY
                .refundEnabled(Boolean.TRUE)
                .refundProcessingMode(RefundProcessingMode.AUTO)
                .refundProcessingDays(5)
                .refundPolicyText(
                        "Eligible refunds are processed back to the original payment source within 5 business days."
                )

                // #296 — RESERVATION LIMITS
                .maxReservationsPerSlot(15)
                .maxReservationsPerDay(80)
                .maxPartySize(12)
                .advanceBookingDays(30)

                // #299 — NOTIFICATION SETTINGS
                .emailNotificationsEnabled(Boolean.TRUE)
                .smsNotificationsEnabled(Boolean.FALSE)
                .whatsappNotificationsEnabled(Boolean.TRUE)
                .pushNotificationsEnabled(Boolean.TRUE)

                // #300 — GOOGLE MAPS
                .googleMapsEnabled(Boolean.TRUE)
                .googleMapsApiKey(null)
                .defaultMapZoom(14)

                // #301 — RAZORPAY
                .razorpayEnabled(Boolean.FALSE)
                .razorpayMode(PaymentGatewayMode.TEST)
                .razorpayKeyId(null)
                .razorpayKeySecret(null)
                .razorpayWebhookSecret(null)

                // #302 — THEME SETTINGS
                .primaryColorHex("#1B365D")
                .secondaryColorHex("#1F6E8C")
                .logoUrl("https://images.godavariskitchen.com/logo.png")
                .darkModeEnabled(Boolean.FALSE)

                // #303 — GENERAL SETTINGS
                .siteName("Godavari's Kitchen")
                .timezone("Asia/Kolkata")
                .defaultCurrency("INR")
                .maintenanceMode(Boolean.FALSE)

                // #304 — APPLICATION CONFIGURATION
                .minSupportedAndroidVersion("1.0.0")
                .minSupportedIosVersion("1.0.0")
                .forceUpdate(Boolean.FALSE)
                .otpExpirySeconds(300)
                .sessionTimeoutMinutes(60)

                .updatedAt(Instant.now())
                .build();
    }

    // ==========================================
    // READ EXISTING SETTINGS
    // ==========================================

    private SystemSettingsConfig readSettings() {

        return settingsRepository.findAll()
                .stream()
                .findFirst()
                .orElseGet(this::buildDefaultSettings);
    }

    // ==========================================
    // CREATE OR RETRIEVE SETTINGS FOR UPDATE
    // ==========================================

    private SystemSettingsConfig getOrCreateForWrite() {

        return settingsRepository.findAll()
                .stream()
                .findFirst()
                .orElseGet(() ->
                        settingsRepository.save(buildDefaultSettings())
                );
    }

    // ==========================================
    // SECRET MASKING
    // ==========================================

    private String maskSecret(String secret) {

        if (secret == null || secret.isBlank()) {
            return null;
        }

        String trimmed = secret.trim();

        if (trimmed.length() <= 4) {
            return "****";
        }

        return "****" + trimmed.substring(trimmed.length() - 4);
    }

    private String resolveUpdatedSecret(
            String incoming,
            String existing) {

        if (incoming == null || incoming.isBlank()) {
            return existing;
        }

        if (incoming.startsWith("****")) {
            return existing;
        }

        return incoming.trim();
    }

    // ==========================================
    // ADMIN SETTINGS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public SystemSettingsResponse getAllSettings() {

        return toAdminResponse(readSettings());
    }

    // ==========================================
    // PUBLIC CUSTOMER SETTINGS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public PublicSettingsResponse getPublicSettings() {

        SystemSettingsConfig cfg = readSettings();

        return PublicSettingsResponse.builder()

                .reservationAdvancePercentage(
                        cfg.getReservationAdvancePercentage()
                )

                .deliveryAdvancePercentage(
                        cfg.getDeliveryAdvancePercentage()
                )

                .cgstPercentage(cfg.getCgstPercentage())
                .sgstPercentage(cfg.getSgstPercentage())
                .serviceChargePercentage(cfg.getServiceChargePercentage())
                .packagingTaxPercentage(cfg.getPackagingTaxPercentage())

                .baseDeliveryCharge(cfg.getBaseDeliveryCharge())
                .perKmDeliveryCharge(cfg.getPerKmDeliveryCharge())
                .freeDeliveryAboveAmount(cfg.getFreeDeliveryAboveAmount())

                .maxDeliveryRadiusKm(cfg.getMaxDeliveryRadiusKm())
                .originLatitude(cfg.getOriginLatitude())
                .originLongitude(cfg.getOriginLongitude())

                .cancellationAllowed(cfg.getCancellationAllowed())
                .cancellationCutoffMinutes(cfg.getCancellationCutoffMinutes())
                .cancellationFeePercentage(cfg.getCancellationFeePercentage())
                .cancellationPolicyText(cfg.getCancellationPolicyText())

                .refundEnabled(cfg.getRefundEnabled())
                .refundProcessingMode(cfg.getRefundProcessingMode())
                .refundProcessingDays(cfg.getRefundProcessingDays())
                .refundPolicyText(cfg.getRefundPolicyText())

                .maxReservationsPerSlot(cfg.getMaxReservationsPerSlot())
                .maxReservationsPerDay(cfg.getMaxReservationsPerDay())
                .maxPartySize(cfg.getMaxPartySize())
                .advanceBookingDays(cfg.getAdvanceBookingDays())

                .googleMapsEnabled(cfg.getGoogleMapsEnabled())
                .defaultMapZoom(cfg.getDefaultMapZoom())

                .primaryColorHex(cfg.getPrimaryColorHex())
                .secondaryColorHex(cfg.getSecondaryColorHex())
                .logoUrl(cfg.getLogoUrl())
                .darkModeEnabled(cfg.getDarkModeEnabled())

                .siteName(cfg.getSiteName())
                .timezone(cfg.getTimezone())
                .defaultCurrency(cfg.getDefaultCurrency())
                .maintenanceMode(cfg.getMaintenanceMode())

                .minSupportedAndroidVersion(
                        cfg.getMinSupportedAndroidVersion()
                )

                .minSupportedIosVersion(
                        cfg.getMinSupportedIosVersion()
                )

                .forceUpdate(cfg.getForceUpdate())
                .otpExpirySeconds(cfg.getOtpExpirySeconds())
                .sessionTimeoutMinutes(cfg.getSessionTimeoutMinutes())

                .build();
    }

    // ==========================================
    // FEATURE #289 — RESERVATION ADVANCE
    // ==========================================

    @Override
    public SystemSettingsResponse updateReservationAdvance(
            ReservationAdvanceRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setReservationAdvancePercentage(
                request.getReservationAdvancePercentage()
        );

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #290 — DELIVERY ADVANCE
    // ==========================================

    @Override
    public SystemSettingsResponse updateDeliveryAdvance(
            DeliveryAdvanceRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setDeliveryAdvancePercentage(
                request.getDeliveryAdvancePercentage()
        );

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #291 — TAX SETTINGS
    // ==========================================

    @Override
    public SystemSettingsResponse updateTaxSettings(
            TaxSettingsRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setCgstPercentage(request.getCgstPercentage());
        cfg.setSgstPercentage(request.getSgstPercentage());

        cfg.setServiceChargePercentage(
                request.getServiceChargePercentage()
        );

        cfg.setPackagingTaxPercentage(
                request.getPackagingTaxPercentage()
        );

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #292 — DELIVERY CHARGES
    // ==========================================

    @Override
    public SystemSettingsResponse updateDeliveryCharges(
            DeliveryChargesRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setBaseDeliveryCharge(request.getBaseDeliveryCharge());
        cfg.setPerKmDeliveryCharge(request.getPerKmDeliveryCharge());

        cfg.setFreeDeliveryAboveAmount(
                request.getFreeDeliveryAboveAmount()
        );

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #293 — DELIVERY RADIUS
    // ==========================================

    @Override
    public SystemSettingsResponse updateDeliveryRadius(
            DeliveryRadiusRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setMaxDeliveryRadiusKm(
                request.getMaxDeliveryRadiusKm()
        );

        cfg.setOriginLatitude(request.getOriginLatitude());
        cfg.setOriginLongitude(request.getOriginLongitude());

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #294 — CANCELLATION POLICY
    // ==========================================

    @Override
    public SystemSettingsResponse updateCancellationPolicy(
            CancellationPolicyRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setCancellationAllowed(
                request.getCancellationAllowed()
        );

        cfg.setCancellationCutoffMinutes(
                request.getCancellationCutoffMinutes()
        );

        cfg.setCancellationFeePercentage(
                request.getCancellationFeePercentage()
        );

        cfg.setCancellationPolicyText(
                request.getCancellationPolicyText()
        );

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #295 — REFUND POLICY
    // ==========================================

    @Override
    public SystemSettingsResponse updateRefundPolicy(
            RefundPolicyRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setRefundEnabled(request.getRefundEnabled());
        cfg.setRefundProcessingMode(request.getRefundProcessingMode());
        cfg.setRefundProcessingDays(request.getRefundProcessingDays());
        cfg.setRefundPolicyText(request.getRefundPolicyText());

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #296 — MAXIMUM RESERVATIONS
    // ==========================================

    @Override
    public SystemSettingsResponse updateMaxReservations(
            MaxReservationsRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setMaxReservationsPerSlot(
                request.getMaxReservationsPerSlot()
        );

        cfg.setMaxReservationsPerDay(
                request.getMaxReservationsPerDay()
        );

        cfg.setMaxPartySize(request.getMaxPartySize());
        cfg.setAdvanceBookingDays(request.getAdvanceBookingDays());

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #297 — EMAIL TEMPLATES
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MessageTemplateResponse> getEmailTemplates() {

        return templateRepository
                .findByChannelOrderByIdAsc(TemplateChannel.EMAIL)
                .stream()
                .map(this::toTemplateResponse)
                .toList();
    }

    @Override
    public MessageTemplateResponse createEmailTemplate(
            MessageTemplateRequest request) {

        return createTemplate(
                TemplateChannel.EMAIL,
                request
        );
    }

    @Override
    public MessageTemplateResponse updateEmailTemplate(
            Long id,
            MessageTemplateRequest request) {

        return updateTemplate(
                TemplateChannel.EMAIL,
                id,
                request
        );
    }

    @Override
    public void deleteEmailTemplate(Long id) {

        deleteTemplate(TemplateChannel.EMAIL, id);
    }

    // ==========================================
    // FEATURE #298 — WHATSAPP TEMPLATES
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<MessageTemplateResponse> getWhatsAppTemplates() {

        return templateRepository
                .findByChannelOrderByIdAsc(TemplateChannel.WHATSAPP)
                .stream()
                .map(this::toTemplateResponse)
                .toList();
    }

    @Override
    public MessageTemplateResponse createWhatsAppTemplate(
            MessageTemplateRequest request) {

        return createTemplate(
                TemplateChannel.WHATSAPP,
                request
        );
    }

    @Override
    public MessageTemplateResponse updateWhatsAppTemplate(
            Long id,
            MessageTemplateRequest request) {

        return updateTemplate(
                TemplateChannel.WHATSAPP,
                id,
                request
        );
    }

    @Override
    public void deleteWhatsAppTemplate(Long id) {

        deleteTemplate(TemplateChannel.WHATSAPP, id);
    }

    // ==========================================
    // CREATE MESSAGE TEMPLATE
    // ==========================================

    private MessageTemplateResponse createTemplate(
            TemplateChannel channel,
            MessageTemplateRequest request) {

        String normalizedCode = request.getTemplateCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (templateRepository
                .existsByChannelAndTemplateCodeIgnoreCase(
                        channel,
                        normalizedCode
                )) {

            throw new IllegalArgumentException(
                    channel
                    + " template already exists with code: "
                    + normalizedCode
            );
        }

        MessageTemplate entity = MessageTemplate.builder()
                .channel(channel)
                .templateCode(normalizedCode)

                .templateName(
                        request.getTemplateName() != null
                                ? request.getTemplateName().trim()
                                : normalizedCode
                )

                .subject(request.getSubject())
                .body(request.getBody())

                .active(
                        request.getActive() != null
                                ? request.getActive()
                                : Boolean.TRUE
                )

                .build();

        return toTemplateResponse(
                templateRepository.save(entity)
        );
    }

    // ==========================================
    // UPDATE MESSAGE TEMPLATE
    // ==========================================

    private MessageTemplateResponse updateTemplate(
            TemplateChannel channel,
            Long id,
            MessageTemplateRequest request) {

        MessageTemplate entity = templateRepository
                .findByIdAndChannel(id, channel)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                channel
                                + " template not found with id: "
                                + id
                        )
                );

        String normalizedCode = request.getTemplateCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (templateRepository
                .existsByChannelAndTemplateCodeIgnoreCaseAndIdNot(
                        channel,
                        normalizedCode,
                        id
                )) {

            throw new IllegalArgumentException(
                    channel
                    + " template already exists with code: "
                    + normalizedCode
            );
        }

        entity.setTemplateCode(normalizedCode);

        if (request.getTemplateName() != null) {

            entity.setTemplateName(
                    request.getTemplateName().trim()
            );
        }

        entity.setSubject(request.getSubject());
        entity.setBody(request.getBody());

        if (request.getActive() != null) {
            entity.setActive(request.getActive());
        }

        return toTemplateResponse(
                templateRepository.save(entity)
        );
    }

    // ==========================================
    // DELETE MESSAGE TEMPLATE
    // ==========================================

    private void deleteTemplate(
            TemplateChannel channel,
            Long id) {

        MessageTemplate entity = templateRepository
                .findByIdAndChannel(id, channel)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                channel
                                + " template not found with id: "
                                + id
                        )
                );

        templateRepository.delete(entity);
    }

    // ==========================================
    // FEATURE #299 — NOTIFICATION SETTINGS
    // ==========================================

    @Override
    public SystemSettingsResponse updateNotificationSettings(
            NotificationSettingsRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setEmailNotificationsEnabled(
                request.getEmailNotificationsEnabled()
        );

        cfg.setSmsNotificationsEnabled(
                request.getSmsNotificationsEnabled()
        );

        cfg.setWhatsappNotificationsEnabled(
                request.getWhatsappNotificationsEnabled()
        );

        cfg.setPushNotificationsEnabled(
                request.getPushNotificationsEnabled()
        );

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #300 — GOOGLE MAPS CONFIGURATION
    // ==========================================

    @Override
    public SystemSettingsResponse updateGoogleMapsConfig(
            GoogleMapsConfigRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setGoogleMapsEnabled(
                request.getGoogleMapsEnabled()
        );

        cfg.setGoogleMapsApiKey(
                resolveUpdatedSecret(
                        request.getGoogleMapsApiKey(),
                        cfg.getGoogleMapsApiKey()
                )
        );

        cfg.setDefaultMapZoom(request.getDefaultMapZoom());

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #301 — RAZORPAY CONFIGURATION
    // ==========================================

    @Override
    public SystemSettingsResponse updateRazorpayConfig(
            RazorpayConfigRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setRazorpayEnabled(request.getRazorpayEnabled());
        cfg.setRazorpayMode(request.getRazorpayMode());

        if (request.getRazorpayKeyId() != null) {

            cfg.setRazorpayKeyId(
                    request.getRazorpayKeyId().trim()
            );
        }

        cfg.setRazorpayKeySecret(
                resolveUpdatedSecret(
                        request.getRazorpayKeySecret(),
                        cfg.getRazorpayKeySecret()
                )
        );

        cfg.setRazorpayWebhookSecret(
                resolveUpdatedSecret(
                        request.getRazorpayWebhookSecret(),
                        cfg.getRazorpayWebhookSecret()
                )
        );

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #302 — THEME SETTINGS
    // ==========================================

    @Override
    public SystemSettingsResponse updateThemeSettings(
            ThemeSettingsRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setPrimaryColorHex(
                request.getPrimaryColorHex()
                        .trim()
                        .toUpperCase(Locale.ROOT)
        );

        cfg.setSecondaryColorHex(
                request.getSecondaryColorHex()
                        .trim()
                        .toUpperCase(Locale.ROOT)
        );

        cfg.setLogoUrl(
                request.getLogoUrl() != null
                        ? request.getLogoUrl().trim()
                        : null
        );

        cfg.setDarkModeEnabled(request.getDarkModeEnabled());

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #303 — GENERAL SETTINGS
    // ==========================================

    @Override
    public SystemSettingsResponse updateGeneralSettings(
            GeneralSettingsRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setSiteName(request.getSiteName().trim());
        cfg.setTimezone(request.getTimezone().trim());

        cfg.setDefaultCurrency(
                request.getDefaultCurrency()
                        .trim()
                        .toUpperCase(Locale.ROOT)
        );

        cfg.setMaintenanceMode(request.getMaintenanceMode());

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // FEATURE #304 — APPLICATION CONFIGURATION
    // ==========================================

    @Override
    public SystemSettingsResponse updateApplicationConfig(
            ApplicationConfigRequest request) {

        SystemSettingsConfig cfg = getOrCreateForWrite();

        cfg.setMinSupportedAndroidVersion(
                request.getMinSupportedAndroidVersion().trim()
        );

        cfg.setMinSupportedIosVersion(
                request.getMinSupportedIosVersion().trim()
        );

        cfg.setForceUpdate(request.getForceUpdate());
        cfg.setOtpExpirySeconds(request.getOtpExpirySeconds());

        cfg.setSessionTimeoutMinutes(
                request.getSessionTimeoutMinutes()
        );

        return toAdminResponse(settingsRepository.save(cfg));
    }

    // ==========================================
    // ADMIN RESPONSE MAPPING
    // ==========================================

    private SystemSettingsResponse toAdminResponse(
            SystemSettingsConfig cfg) {

        return SystemSettingsResponse.builder()

                .id(cfg.getId())

                .reservationAdvancePercentage(
                        cfg.getReservationAdvancePercentage()
                )

                .deliveryAdvancePercentage(
                        cfg.getDeliveryAdvancePercentage()
                )

                .cgstPercentage(cfg.getCgstPercentage())
                .sgstPercentage(cfg.getSgstPercentage())
                .serviceChargePercentage(cfg.getServiceChargePercentage())
                .packagingTaxPercentage(cfg.getPackagingTaxPercentage())

                .baseDeliveryCharge(cfg.getBaseDeliveryCharge())
                .perKmDeliveryCharge(cfg.getPerKmDeliveryCharge())
                .freeDeliveryAboveAmount(cfg.getFreeDeliveryAboveAmount())

                .maxDeliveryRadiusKm(cfg.getMaxDeliveryRadiusKm())
                .originLatitude(cfg.getOriginLatitude())
                .originLongitude(cfg.getOriginLongitude())

                .cancellationAllowed(cfg.getCancellationAllowed())
                .cancellationCutoffMinutes(cfg.getCancellationCutoffMinutes())
                .cancellationFeePercentage(cfg.getCancellationFeePercentage())
                .cancellationPolicyText(cfg.getCancellationPolicyText())

                .refundEnabled(cfg.getRefundEnabled())
                .refundProcessingMode(cfg.getRefundProcessingMode())
                .refundProcessingDays(cfg.getRefundProcessingDays())
                .refundPolicyText(cfg.getRefundPolicyText())

                .maxReservationsPerSlot(cfg.getMaxReservationsPerSlot())
                .maxReservationsPerDay(cfg.getMaxReservationsPerDay())
                .maxPartySize(cfg.getMaxPartySize())
                .advanceBookingDays(cfg.getAdvanceBookingDays())

                .emailNotificationsEnabled(
                        cfg.getEmailNotificationsEnabled()
                )

                .smsNotificationsEnabled(
                        cfg.getSmsNotificationsEnabled()
                )

                .whatsappNotificationsEnabled(
                        cfg.getWhatsappNotificationsEnabled()
                )

                .pushNotificationsEnabled(
                        cfg.getPushNotificationsEnabled()
                )

                .googleMapsEnabled(cfg.getGoogleMapsEnabled())

                .googleMapsApiKeyMasked(
                        maskSecret(cfg.getGoogleMapsApiKey())
                )

                .defaultMapZoom(cfg.getDefaultMapZoom())

                .razorpayEnabled(cfg.getRazorpayEnabled())
                .razorpayMode(cfg.getRazorpayMode())
                .razorpayKeyId(cfg.getRazorpayKeyId())

                .razorpayKeySecretMasked(
                        maskSecret(cfg.getRazorpayKeySecret())
                )

                .razorpayWebhookSecretMasked(
                        maskSecret(cfg.getRazorpayWebhookSecret())
                )

                .primaryColorHex(cfg.getPrimaryColorHex())
                .secondaryColorHex(cfg.getSecondaryColorHex())
                .logoUrl(cfg.getLogoUrl())
                .darkModeEnabled(cfg.getDarkModeEnabled())

                .siteName(cfg.getSiteName())
                .timezone(cfg.getTimezone())
                .defaultCurrency(cfg.getDefaultCurrency())
                .maintenanceMode(cfg.getMaintenanceMode())

                .minSupportedAndroidVersion(
                        cfg.getMinSupportedAndroidVersion()
                )

                .minSupportedIosVersion(
                        cfg.getMinSupportedIosVersion()
                )

                .forceUpdate(cfg.getForceUpdate())
                .otpExpirySeconds(cfg.getOtpExpirySeconds())

                .sessionTimeoutMinutes(
                        cfg.getSessionTimeoutMinutes()
                )

                .updatedAt(cfg.getUpdatedAt())

                .build();
    }

    // ==========================================
    // MESSAGE TEMPLATE RESPONSE MAPPING
    // ==========================================

    private MessageTemplateResponse toTemplateResponse(
            MessageTemplate tpl) {

        return MessageTemplateResponse.builder()

                .id(tpl.getId())
                .channel(tpl.getChannel())
                .templateCode(tpl.getTemplateCode())
                .templateName(tpl.getTemplateName())
                .subject(tpl.getSubject())
                .body(tpl.getBody())
                .active(tpl.getActive())
                .createdAt(tpl.getCreatedAt())
                .updatedAt(tpl.getUpdatedAt())

                .build();
    }
}