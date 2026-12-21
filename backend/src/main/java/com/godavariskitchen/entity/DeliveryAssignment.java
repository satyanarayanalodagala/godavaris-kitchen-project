package com.godavariskitchen.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import com.godavariskitchen.enums.DeliveryAssignmentStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "delivery_assignments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryAssignment {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "delivery_code", nullable = false, unique = true, length = 35)
    private String deliveryCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_partner_id", nullable = false)
    private DeliveryPartner deliveryPartner;

    @Column(name = "reference_order_id", nullable = false)
    private Long referenceOrderId;

    @Column(name = "kot_number", length = 35)
    private String kotNumber;

    @Column(name = "customer_name", nullable = false, length = 120)
    private String customerName;

    @Column(name = "customer_phone", nullable = false, length = 20)
    private String customerPhone;

    @Column(name = "order_items_summary", nullable = false, length = 500)
    private String orderItemsSummary;

    @Column(name = "order_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal orderAmount;

    @Column(name = "cash_on_delivery", nullable = false)
    @Builder.Default
    private Boolean cashOnDelivery = false;

    @Column(name = "cod_amount_to_collect", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal codAmountToCollect = BigDecimal.ZERO;

    // Pickup (Godavari's Kitchen, Pushkar Ghat, Rajamahendravaram)
    @Column(name = "pickup_address", nullable = false, length = 300)
    @Builder.Default
    private String pickupAddress = "Godavari's Kitchen, Pushkar Ghat, Rajamahendravaram - 533101";

    @Column(name = "pickup_latitude", nullable = false)
    @Builder.Default
    private Double pickupLatitude = 16.9994;

    @Column(name = "pickup_longitude", nullable = false)
    @Builder.Default
    private Double pickupLongitude = 81.7712;

    // Drop location
    @Column(name = "drop_address", nullable = false, length = 350)
    private String dropAddress;

    @Column(name = "drop_landmark", length = 150)
    private String dropLandmark;

    @Column(name = "drop_latitude", nullable = false)
    private Double dropLatitude;

    @Column(name = "drop_longitude", nullable = false)
    private Double dropLongitude;

    // Live GPS coordinates during delivery (#168)
    @Column(name = "live_latitude")
    private Double liveLatitude;

    @Column(name = "live_longitude")
    private Double liveLongitude;

    @Column(name = "last_gps_ping_at")
    private LocalDateTime lastGpsPingAt;

    // Google Maps Navigation URL (#167)
    @Column(name = "google_maps_navigation_url", length = 600)
    private String googleMapsNavigationUrl;

    // ETA (#169)
    @Column(name = "estimated_distance_km", nullable = false)
    @Builder.Default
    private Double estimatedDistanceKm = 3.5;

    @Column(name = "estimated_arrival_minutes", nullable = false)
    @Builder.Default
    private Integer estimatedArrivalMinutes = 20;

    @Column(name = "estimated_delivery_at")
    private LocalDateTime estimatedDeliveryAt;

    // Status & Notes (#170, #175)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private DeliveryAssignmentStatus status = DeliveryAssignmentStatus.ASSIGNED;

    @Column(name = "delivery_notes", length = 600)
    private String deliveryNotes;

    @Column(name = "rejection_reason", length = 300)
    private String rejectionReason;

    // OTP Verification (#176)
    @Column(name = "delivery_otp", nullable = false, length = 6)
    private String deliveryOtp;

    @Column(name = "otp_verified", nullable = false)
    @Builder.Default
    private Boolean otpVerified = false;

    @Column(name = "otp_verified_at")
    private LocalDateTime otpVerifiedAt;

    // Earnings (#173)
    @Column(name = "delivery_fee_earned", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal deliveryFeeEarned = new BigDecimal("45.00");

    @Column(name = "tip_amount", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal tipAmount = BigDecimal.ZERO;

    @Column(name = "surge_bonus", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal surgeBonus = BigDecimal.ZERO;

    // Ratings (#172)
    @Column(name = "customer_rating")
    private Integer customerRating;

    @Column(name = "customer_feedback", length = 400)
    private String customerFeedback;

    // Lifecycle Timestamps
    @Column(name = "assigned_at", nullable = false)
    private LocalDateTime assignedAt;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    @Column(name = "picked_up_at")
    private LocalDateTime pickedUpAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "deliveryAssignment", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("eventTime ASC")
    @Builder.Default
    private List<DeliveryTrackingLog> trackingLogs = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now(IST_ZONE);
        this.createdAt = now;
        this.updatedAt = now;
        if (this.assignedAt == null) {
            this.assignedAt = now;
        }
        if (this.estimatedDeliveryAt == null) {
            this.estimatedDeliveryAt = now.plusMinutes(
                    this.estimatedArrivalMinutes != null ? this.estimatedArrivalMinutes : 20);
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now(IST_ZONE);
    }
}