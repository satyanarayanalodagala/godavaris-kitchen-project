package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

import com.godavariskitchen.enums.PaymentGatewayMode;
import com.godavariskitchen.enums.RefundProcessingMode;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemSettingsResponse {

    private Long id;

    // #289 & #290
    private BigDecimal reservationAdvancePercentage;
    private BigDecimal deliveryAdvancePercentage;

    // #291
    private BigDecimal cgstPercentage;
    private BigDecimal sgstPercentage;
    private BigDecimal serviceChargePercentage;
    private BigDecimal packagingTaxPercentage;

    // #292
    private BigDecimal baseDeliveryCharge;
    private BigDecimal perKmDeliveryCharge;
    private BigDecimal freeDeliveryAboveAmount;

    // #293
    private BigDecimal maxDeliveryRadiusKm;
    private Double originLatitude;
    private Double originLongitude;

    // #294
    private Boolean cancellationAllowed;
    private Integer cancellationCutoffMinutes;
    private BigDecimal cancellationFeePercentage;
    private String cancellationPolicyText;

    // #295
    private Boolean refundEnabled;
    private RefundProcessingMode refundProcessingMode;
    private Integer refundProcessingDays;
    private String refundPolicyText;

    // #296
    private Integer maxReservationsPerSlot;
    private Integer maxReservationsPerDay;
    private Integer maxPartySize;
    private Integer advanceBookingDays;

    // #299
    private Boolean emailNotificationsEnabled;
    private Boolean smsNotificationsEnabled;
    private Boolean whatsappNotificationsEnabled;
    private Boolean pushNotificationsEnabled;

    // #300
    private Boolean googleMapsEnabled;
    private String googleMapsApiKeyMasked;
    private Integer defaultMapZoom;

    // #301
    private Boolean razorpayEnabled;
    private PaymentGatewayMode razorpayMode;
    private String razorpayKeyId;
    private String razorpayKeySecretMasked;
    private String razorpayWebhookSecretMasked;

    // #302
    private String primaryColorHex;
    private String secondaryColorHex;
    private String logoUrl;
    private Boolean darkModeEnabled;

    // #303
    private String siteName;
    private String timezone;
    private String defaultCurrency;
    private Boolean maintenanceMode;

    // #304
    private String minSupportedAndroidVersion;
    private String minSupportedIosVersion;
    private Boolean forceUpdate;
    private Integer otpExpirySeconds;
    private Integer sessionTimeoutMinutes;

    private Instant updatedAt;
}