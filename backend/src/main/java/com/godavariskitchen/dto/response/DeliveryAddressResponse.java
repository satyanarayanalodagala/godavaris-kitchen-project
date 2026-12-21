package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.AddressLabel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryAddressResponse {

    private Long id;
    private Long customerId;
    private AddressLabel label;
    private String recipientName;
    private String contactPhone;
    private String flatOrHouseNo;
    private String streetAddress;
    private String landmark;
    private String area;
    private String city;
    private String pincode;
    private Double latitude;
    private Double longitude;
    private String formattedAddress;
    private Boolean defaultAddress;
    private Double distanceFromRestaurantKm;
    private Boolean serviceable;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime updatedAt;
}