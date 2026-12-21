package com.godavariskitchen.dto.response;

import java.math.BigDecimal;

import com.godavariskitchen.enums.DeliveryPartnerDutyStatus;
import com.godavariskitchen.enums.DeliveryVehicleType;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DeliveryPartnerProfileResponse {
    private Long id;
    private String partnerCode;
    private String fullName;
    private String phone;
    private String email;
    private DeliveryVehicleType vehicleType;
    private String vehicleNumber;
    private String drivingLicenseNumber;
    private String assignedZone;
    private String upiId;
    private String bankAccountMasked;
    private String emergencyContactPhone;
    private String profileImageUrl;
    private Boolean availableForOrders;
    private DeliveryPartnerDutyStatus dutyStatus;
    private Double currentLatitude;
    private Double currentLongitude;
    private String lastLocationUpdatedAt;
    private Double averageRating;
    private Integer totalRatingsCount;
    private Integer completedDeliveriesCount;
    private BigDecimal perDeliveryBasePay;
    private BigDecimal totalEarnings;
    private BigDecimal pendingPayoutBalance;
    private Boolean active;
    private String lastLoginAt;
    private String createdAt;
}