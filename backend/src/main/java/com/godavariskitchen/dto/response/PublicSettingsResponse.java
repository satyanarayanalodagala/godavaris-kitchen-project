package com.godavariskitchen.dto.response;

import java.math.BigDecimal;

import com.godavariskitchen.enums.RefundProcessingMode;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PublicSettingsResponse {

    private BigDecimal reservationAdvancePercentage;
    private BigDecimal deliveryAdvancePercentage;

    private BigDecimal cgstPercentage;
    private BigDecimal sgstPercentage;
    private BigDecimal serviceChargePercentage;
    private BigDecimal packagingTaxPercentage;

    private BigDecimal baseDeliveryCharge;
    private BigDecimal perKmDeliveryCharge;
    private BigDecimal freeDeliveryAboveAmount;

    private BigDecimal maxDeliveryRadiusKm;
    private Double originLatitude;
    private Double originLongitude;

    private Boolean cancellationAllowed;
    private Integer cancellationCutoffMinutes;
    private BigDecimal cancellationFeePercentage;
    private String cancellationPolicyText;

    private Boolean refundEnabled;
    private RefundProcessingMode refundProcessingMode;
    private Integer refundProcessingDays;
    private String refundPolicyText;

    private Integer maxReservationsPerSlot;
    private Integer maxReservationsPerDay;
    private Integer maxPartySize;
    private Integer advanceBookingDays;

    private Boolean googleMapsEnabled;
    private Integer defaultMapZoom;

    private String primaryColorHex;
    private String secondaryColorHex;
    private String logoUrl;
    private Boolean darkModeEnabled;

    private String siteName;
    private String timezone;
    private String defaultCurrency;
    private Boolean maintenanceMode;

    private String minSupportedAndroidVersion;
    private String minSupportedIosVersion;
    private Boolean forceUpdate;
    private Integer otpExpirySeconds;
    private Integer sessionTimeoutMinutes;
}