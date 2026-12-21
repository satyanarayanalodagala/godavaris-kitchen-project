package com.godavariskitchen.service;

import java.util.List;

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

public interface SystemSettingsService {

    SystemSettingsResponse getAllSettings();

    PublicSettingsResponse getPublicSettings();

    // #289 Reservation Advance Percentage
    SystemSettingsResponse updateReservationAdvance(ReservationAdvanceRequest request);

    // #290 Delivery Advance Percentage
    SystemSettingsResponse updateDeliveryAdvance(DeliveryAdvanceRequest request);

    // #291 Tax Settings
    SystemSettingsResponse updateTaxSettings(TaxSettingsRequest request);

    // #292 Delivery Charges
    SystemSettingsResponse updateDeliveryCharges(DeliveryChargesRequest request);

    // #293 Delivery Radius
    SystemSettingsResponse updateDeliveryRadius(DeliveryRadiusRequest request);

    // #294 Cancellation Policy
    SystemSettingsResponse updateCancellationPolicy(CancellationPolicyRequest request);

    // #295 Refund Policy
    SystemSettingsResponse updateRefundPolicy(RefundPolicyRequest request);

    // #296 Maximum Reservations
    SystemSettingsResponse updateMaxReservations(MaxReservationsRequest request);

    // #297 Email Templates
    List<MessageTemplateResponse> getEmailTemplates();

    MessageTemplateResponse createEmailTemplate(MessageTemplateRequest request);

    MessageTemplateResponse updateEmailTemplate(Long id, MessageTemplateRequest request);

    void deleteEmailTemplate(Long id);

    // #298 WhatsApp Templates
    List<MessageTemplateResponse> getWhatsAppTemplates();

    MessageTemplateResponse createWhatsAppTemplate(MessageTemplateRequest request);

    MessageTemplateResponse updateWhatsAppTemplate(Long id, MessageTemplateRequest request);

    void deleteWhatsAppTemplate(Long id);

    // #299 Notification Settings
    SystemSettingsResponse updateNotificationSettings(NotificationSettingsRequest request);

    // #300 Google Maps Configuration
    SystemSettingsResponse updateGoogleMapsConfig(GoogleMapsConfigRequest request);

    // #301 Razorpay Configuration
    SystemSettingsResponse updateRazorpayConfig(RazorpayConfigRequest request);

    // #302 Theme Settings
    SystemSettingsResponse updateThemeSettings(ThemeSettingsRequest request);

    // #303 General Settings
    SystemSettingsResponse updateGeneralSettings(GeneralSettingsRequest request);

    // #304 Application Configuration
    SystemSettingsResponse updateApplicationConfig(ApplicationConfigRequest request);
}