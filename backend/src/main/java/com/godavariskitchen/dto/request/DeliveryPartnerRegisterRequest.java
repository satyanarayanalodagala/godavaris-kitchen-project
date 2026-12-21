package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.DeliveryVehicleType;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DeliveryPartnerRegisterRequest {

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Phone number is required")
    private String phone;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;

    private DeliveryVehicleType vehicleType;

    @NotBlank(message = "Vehicle registration number is required")
    private String vehicleNumber;

    private String drivingLicenseNumber;

    private String assignedZone;

    private String upiId;

    private String bankAccountMasked;

    private String emergencyContactPhone;
}