package com.godavariskitchen.entity;

import java.math.BigDecimal;
import java.time.Instant;

import org.hibernate.annotations.UpdateTimestamp;

import com.godavariskitchen.enums.PaymentGatewayMode;
import com.godavariskitchen.enums.RefundProcessingMode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "system_settings_config")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemSettingsConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // #289 Reservation Advance Percentage
    @Column(precision = 5, scale = 2)
    private BigDecimal reservationAdvancePercentage;

    // #290 Delivery Advance Percentage
    @Column(precision = 5, scale = 2)
    private BigDecimal deliveryAdvancePercentage;

    // #291 Tax Settings
    @Column(precision = 5, scale = 2)
    private BigDecimal cgstPercentage;

    @Column(precision = 5, scale = 2)
    private BigDecimal sgstPercentage;

    @Column(precision = 5, scale = 2)
    private BigDecimal serviceChargePercentage;

    @Column(precision = 5, scale = 2)
    private BigDecimal packagingTaxPercentage;

    // #292 Delivery Charges
    @Column(precision = 10, scale = 2)
    private BigDecimal baseDeliveryCharge;

    @Column(precision = 10, scale = 2)
    private BigDecimal perKmDeliveryCharge;

    @Column(precision = 10, scale = 2)
    private BigDecimal freeDeliveryAboveAmount;

    // #293 Delivery Radius
    @Column(precision = 6, scale = 2)
    private BigDecimal maxDeliveryRadiusKm;

    private Double originLatitude;
    private Double originLongitude;

    // #294 Cancellation Policy
    private Boolean cancellationAllowed;
    private Integer cancellationCutoffMinutes;

    @Column(precision = 5, scale = 2)
    private BigDecimal cancellationFeePercentage;

    @Column(columnDefinition = "TEXT")
    private String cancellationPolicyText;

    // #295 Refund Policy
    private Boolean refundEnabled;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private RefundProcessingMode refundProcessingMode;

    private Integer refundProcessingDays;

    @Column(columnDefinition = "TEXT")
    private String refundPolicyText;

    // #296 Maximum Reservations
    private Integer maxReservationsPerSlot;
    private Integer maxReservationsPerDay;
    private Integer maxPartySize;
    private Integer advanceBookingDays;

    // #299 Notification Settings
    private Boolean emailNotificationsEnabled;
    private Boolean smsNotificationsEnabled;
    private Boolean whatsappNotificationsEnabled;
    private Boolean pushNotificationsEnabled;

    // #300 Google Maps Configuration
    private Boolean googleMapsEnabled;

    @Column(length = 255)
    private String googleMapsApiKey;

    private Integer defaultMapZoom;

    // #301 Razorpay Configuration
    private Boolean razorpayEnabled;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentGatewayMode razorpayMode;

    @Column(length = 120)
    private String razorpayKeyId;

    @Column(length = 255)
    private String razorpayKeySecret;

    @Column(length = 255)
    private String razorpayWebhookSecret;

    // #302 Theme Settings
    @Column(length = 20)
    private String primaryColorHex;

    @Column(length = 20)
    private String secondaryColorHex;

    @Column(length = 500)
    private String logoUrl;

    private Boolean darkModeEnabled;

    // #303 General Settings
    @Column(length = 150)
    private String siteName;

    @Column(length = 80)
    private String timezone;

    @Column(length = 10)
    private String defaultCurrency;

    private Boolean maintenanceMode;

    // #304 Application Configuration
    @Column(length = 30)
    private String minSupportedAndroidVersion;

    @Column(length = 30)
    private String minSupportedIosVersion;

    private Boolean forceUpdate;
    private Integer otpExpirySeconds;
    private Integer sessionTimeoutMinutes;

    @UpdateTimestamp
    private Instant updatedAt;
}