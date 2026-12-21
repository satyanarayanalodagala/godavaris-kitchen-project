package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.DeliveryVehicleType;

import lombok.Data;

@Data
public class DeliveryPartnerProfileUpdateRequest {

    private String fullName;

    private String phone;

    private DeliveryVehicleType vehicleType;

    private String vehicleNumber;

    private String drivingLicenseNumber;

    private String assignedZone;

    private String upiId;

    private String bankAccountMasked;

    private String emergencyContactPhone;

    private String profileImageUrl;
}