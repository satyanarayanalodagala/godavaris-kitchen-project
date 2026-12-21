package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
import com.godavariskitchen.service.SystemSettingsService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SystemSettingsController {

    private final SystemSettingsService settingsService;

    @GetMapping("/settings/public")
    public ResponseEntity<PublicSettingsResponse> getPublicSettings() {
        return ResponseEntity.ok(settingsService.getPublicSettings());
    }

    @GetMapping("/admin/settings/overview")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> getAllSettings() {
        return ResponseEntity.ok(settingsService.getAllSettings());
    }

    // #289 Reservation Advance Percentage
    @PutMapping("/admin/settings/reservation-advance")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateReservationAdvance(
            @Valid @RequestBody ReservationAdvanceRequest request) {
        return ResponseEntity.ok(settingsService.updateReservationAdvance(request));
    }

    // #290 Delivery Advance Percentage
    @PutMapping("/admin/settings/delivery-advance")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateDeliveryAdvance(
            @Valid @RequestBody DeliveryAdvanceRequest request) {
        return ResponseEntity.ok(settingsService.updateDeliveryAdvance(request));
    }

    // #291 Tax Settings
    @PutMapping("/admin/settings/tax")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateTaxSettings(
            @Valid @RequestBody TaxSettingsRequest request) {
        return ResponseEntity.ok(settingsService.updateTaxSettings(request));
    }

    // #292 Delivery Charges
    @PutMapping("/admin/settings/delivery-charges")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateDeliveryCharges(
            @Valid @RequestBody DeliveryChargesRequest request) {
        return ResponseEntity.ok(settingsService.updateDeliveryCharges(request));
    }

    // #293 Delivery Radius
    @PutMapping("/admin/settings/delivery-radius")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateDeliveryRadius(
            @Valid @RequestBody DeliveryRadiusRequest request) {
        return ResponseEntity.ok(settingsService.updateDeliveryRadius(request));
    }

    // #294 Cancellation Policy
    @PutMapping("/admin/settings/cancellation-policy")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateCancellationPolicy(
            @Valid @RequestBody CancellationPolicyRequest request) {
        return ResponseEntity.ok(settingsService.updateCancellationPolicy(request));
    }

    // #295 Refund Policy
    @PutMapping("/admin/settings/refund-policy")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateRefundPolicy(
            @Valid @RequestBody RefundPolicyRequest request) {
        return ResponseEntity.ok(settingsService.updateRefundPolicy(request));
    }

    // #296 Maximum Reservations
    @PutMapping("/admin/settings/max-reservations")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateMaxReservations(
            @Valid @RequestBody MaxReservationsRequest request) {
        return ResponseEntity.ok(settingsService.updateMaxReservations(request));
    }

    // #297 Email Templates
    @GetMapping("/admin/settings/email-templates")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<MessageTemplateResponse>> getEmailTemplates() {
        return ResponseEntity.ok(settingsService.getEmailTemplates());
    }

    @PostMapping("/admin/settings/email-templates")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageTemplateResponse> createEmailTemplate(
            @Valid @RequestBody MessageTemplateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(settingsService.createEmailTemplate(request));
    }

    @PutMapping("/admin/settings/email-templates/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageTemplateResponse> updateEmailTemplate(
            @PathVariable Long id,
            @Valid @RequestBody MessageTemplateRequest request) {
        return ResponseEntity.ok(settingsService.updateEmailTemplate(id, request));
    }

    @DeleteMapping("/admin/settings/email-templates/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteEmailTemplate(@PathVariable Long id) {
        settingsService.deleteEmailTemplate(id);
        return ResponseEntity.noContent().build();
    }

    // #298 WhatsApp Templates
    @GetMapping("/admin/settings/whatsapp-templates")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<MessageTemplateResponse>> getWhatsAppTemplates() {
        return ResponseEntity.ok(settingsService.getWhatsAppTemplates());
    }

    @PostMapping("/admin/settings/whatsapp-templates")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageTemplateResponse> createWhatsAppTemplate(
            @Valid @RequestBody MessageTemplateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(settingsService.createWhatsAppTemplate(request));
    }

    @PutMapping("/admin/settings/whatsapp-templates/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageTemplateResponse> updateWhatsAppTemplate(
            @PathVariable Long id,
            @Valid @RequestBody MessageTemplateRequest request) {
        return ResponseEntity.ok(settingsService.updateWhatsAppTemplate(id, request));
    }

    @DeleteMapping("/admin/settings/whatsapp-templates/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteWhatsAppTemplate(@PathVariable Long id) {
        settingsService.deleteWhatsAppTemplate(id);
        return ResponseEntity.noContent().build();
    }

    // #299 Notification Settings
    @PutMapping("/admin/settings/notifications")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateNotificationSettings(
            @Valid @RequestBody NotificationSettingsRequest request) {
        return ResponseEntity.ok(settingsService.updateNotificationSettings(request));
    }

    // #300 Google Maps Configuration
    @PutMapping("/admin/settings/google-maps")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateGoogleMapsConfig(
            @Valid @RequestBody GoogleMapsConfigRequest request) {
        return ResponseEntity.ok(settingsService.updateGoogleMapsConfig(request));
    }

    // #301 Razorpay Configuration
    @PutMapping("/admin/settings/razorpay")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateRazorpayConfig(
            @Valid @RequestBody RazorpayConfigRequest request) {
        return ResponseEntity.ok(settingsService.updateRazorpayConfig(request));
    }

    // #302 Theme Settings
    @PutMapping("/admin/settings/theme")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateThemeSettings(
            @Valid @RequestBody ThemeSettingsRequest request) {
        return ResponseEntity.ok(settingsService.updateThemeSettings(request));
    }

    // #303 General Settings
    @PutMapping("/admin/settings/general")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateGeneralSettings(
            @Valid @RequestBody GeneralSettingsRequest request) {
        return ResponseEntity.ok(settingsService.updateGeneralSettings(request));
    }

    // #304 Application Configuration
    @PutMapping("/admin/settings/application")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SystemSettingsResponse> updateApplicationConfig(
            @Valid @RequestBody ApplicationConfigRequest request) {
        return ResponseEntity.ok(settingsService.updateApplicationConfig(request));
    }
}