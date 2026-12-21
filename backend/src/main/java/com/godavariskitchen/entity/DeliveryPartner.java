package com.godavariskitchen.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;

import com.godavariskitchen.enums.DeliveryPartnerDutyStatus;
import com.godavariskitchen.enums.DeliveryVehicleType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "delivery_partners")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryPartner {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "partner_code", nullable = false, unique = true, length = 30)
    private String partnerCode;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, unique = true, length = 20)
    private String phone;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 30)
    @Builder.Default
    private DeliveryVehicleType vehicleType = DeliveryVehicleType.BIKE;

    @Column(name = "vehicle_number", nullable = false, length = 30)
    private String vehicleNumber;

    @Column(name = "driving_license_number", length = 50)
    private String drivingLicenseNumber;

    @Column(name = "assigned_zone", length = 100)
    @Builder.Default
    private String assignedZone = "Rajamahendravaram Central & Pushkar Ghat";

    @Column(name = "upi_id", length = 80)
    private String upiId;

    @Column(name = "bank_account_masked", length = 40)
    private String bankAccountMasked;

    @Column(name = "emergency_contact_phone", length = 20)
    private String emergencyContactPhone;

    @Column(name = "profile_image_url", length = 300)
    private String profileImageUrl;

    @Column(name = "available_for_orders", nullable = false)
    @Builder.Default
    private Boolean availableForOrders = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "duty_status", nullable = false, length = 30)
    @Builder.Default
    private DeliveryPartnerDutyStatus dutyStatus = DeliveryPartnerDutyStatus.ONLINE;

    @Column(name = "current_latitude")
    @Builder.Default
    private Double currentLatitude = 16.9994;

    @Column(name = "current_longitude")
    @Builder.Default
    private Double currentLongitude = 81.7712;

    @Column(name = "last_location_updated_at")
    private LocalDateTime lastLocationUpdatedAt;

    @Column(name = "average_rating", nullable = false)
    @Builder.Default
    private Double averageRating = 5.0;

    @Column(name = "total_ratings_count", nullable = false)
    @Builder.Default
    private Integer totalRatingsCount = 0;

    @Column(name = "completed_deliveries_count", nullable = false)
    @Builder.Default
    private Integer completedDeliveriesCount = 0;

    @Column(name = "per_delivery_base_pay", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal perDeliveryBasePay = new BigDecimal("45.00");

    @Column(name = "total_earnings", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal totalEarnings = BigDecimal.ZERO;

    @Column(name = "pending_payout_balance", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal pendingPayoutBalance = BigDecimal.ZERO;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now(IST_ZONE);
        this.createdAt = now;
        this.updatedAt = now;
        if (this.lastLocationUpdatedAt == null) {
            this.lastLocationUpdatedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now(IST_ZONE);
    }
}