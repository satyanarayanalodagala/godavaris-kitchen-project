package com.godavariskitchen.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContactInfoUpdateRequest {

    private String primaryPhone;
    private String secondaryPhone;
    private String contactEmail;
    private String supportEmail;
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String pincode;
    private String googleMapsUrl;
    private Double latitude;
    private Double longitude;
}