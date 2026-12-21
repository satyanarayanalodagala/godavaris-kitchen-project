package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateAddressRequest {

    // ==========================================
    // ADDRESS LINE 1
    // ==========================================

    @NotBlank(message = "Address line 1 is required")
    @Size(
            max = 100,
            message = "Address line 1 cannot exceed 100 characters"
    )
    private String addressLine1;


    // ==========================================
    // ADDRESS LINE 2
    // ==========================================

    @Size(
            max = 100,
            message = "Address line 2 cannot exceed 100 characters"
    )
    private String addressLine2;


    // ==========================================
    // CITY
    // ==========================================

    @NotBlank(message = "City is required")
    @Size(
            max = 50,
            message = "City cannot exceed 50 characters"
    )
    private String city;


    // ==========================================
    // STATE
    // ==========================================

    @NotBlank(message = "State is required")
    @Size(
            max = 50,
            message = "State cannot exceed 50 characters"
    )
    private String state;


    // ==========================================
    // PINCODE
    // ==========================================

    @NotBlank(message = "Pincode is required")
    @Pattern(
            regexp = "^[0-9]{6}$",
            message = "Pincode must be a valid 6-digit number"
    )
    private String pincode;


    // ==========================================
    // COUNTRY
    // ==========================================

    @NotBlank(message = "Country is required")
    @Size(
            max = 50,
            message = "Country cannot exceed 50 characters"
    )
    private String country;


    // ==========================================
    // ADDRESS TYPE
    // ==========================================

    private String addressType;


    // ==========================================
    // DEFAULT ADDRESS
    // ==========================================

    private Boolean defaultAddress;
}