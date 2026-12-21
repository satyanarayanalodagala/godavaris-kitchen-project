package com.godavariskitchen.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.godavariskitchen.enums.DeliveryStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "home_deliveries")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HomeDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 35)
    private String trackingNumber;

    private Long orderOnlineId;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private Long addressId;

    @Column(nullable = false, length = 500)
    private String fullDeliveryAddress;

    @Column(nullable = false, length = 10)
    private String pincode;

    @Column(nullable = false)
    private Double destinationLatitude;

    @Column(nullable = false)
    private Double destinationLongitude;

    private Long deliveryZoneId;

    @Column(length = 100)
    private String deliveryZoneName;

    @Column(nullable = false)
    private Double distanceKm;

    // Charges Breakdown (#119)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal orderSubtotal;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal deliveryCharge;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal packagingCharge;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal taxAmount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalDeliveryFee;

    @Builder.Default
    @Column(nullable = false)
    private Boolean freeDeliveryApplied = false;

    // Status & Scheduling (#120, #130)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DeliveryStatus status;

    @Builder.Default
    @Column(nullable = false)
    private Boolean scheduledDelivery = false;

    private LocalDateTime scheduledDeliveryTime;

    @Builder.Default
    @Column(nullable = false)
    private Integer rescheduleCount = 0;

    // Delivery Instructions (#121)
    @Column(length = 500)
    private String deliveryInstructions;

    @Builder.Default
    @Column(nullable = false)
    private Boolean contactlessDelivery = false;

    @Column(length = 30)
    private String gatePassCode;

    @Column(length = 15)
    private String alternatePhone;

    // Driver Assignment (#122)
    private Long driverId;

    @Column(length = 100)
    private String driverName;

    @Column(length = 15)
    private String driverPhone;

    @Column(length = 30)
    private String vehicleNumber;

    // Live Tracking & ETA (#123 & #124)
    private Double currentDriverLatitude;

    private Double currentDriverLongitude;

    @Column(length = 200)
    private String currentLocationLabel;

    private Double remainingDistanceKm;

    private Integer estimatedMinutesRemaining;

    private LocalDateTime estimatedArrivalTime;

    private LocalDateTime lastLocationUpdatedAt;

    // Delivery OTP (#126)
    @Column(length = 6)
    private String deliveryOtp;

    @Builder.Default
    @Column(nullable = false)
    private Boolean otpVerified = false;

    @Builder.Default
    @Column(nullable = false)
    private Integer otpFailedAttempts = 0;

    // Cancellation (#129)
    private LocalDateTime cancelledAt;

    @Column(length = 500)
    private String cancellationReason;

    @Column(length = 50)
    private String cancelledBy;

    @Column(precision = 10, scale = 2)
    private BigDecimal refundAmount;

    // Feedback & Delivery Confirmation (#131 & #133)
    @Builder.Default
    @Column(nullable = false)
    private Boolean feedbackSubmitted = false;

    @Builder.Default
    @Column(nullable = false)
    private Boolean customerConfirmedReceipt = false;

    private LocalDateTime customerConfirmedAt;

    @Column(length = 40)
    private String proofOfDeliveryCode;

    @Column(length = 300)
    private String doorstepPhotoUrl;

    // Lifecycle Timestamps
    private LocalDateTime assignedAt;

    private LocalDateTime pickedUpAt;

    private LocalDateTime deliveredAt;

    // Timeline (#125)
    @OneToMany(mappedBy = "delivery", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("eventTime ASC")
    @Builder.Default
    private List<DeliveryTimelineEvent> timelineEvents = new ArrayList<>();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public void addTimelineEvent(DeliveryTimelineEvent event) {
        event.setDelivery(this);
        this.timelineEvents.add(event);
    }
}