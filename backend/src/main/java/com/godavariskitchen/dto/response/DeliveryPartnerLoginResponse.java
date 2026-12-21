package com.godavariskitchen.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DeliveryPartnerLoginResponse {
    private String token;
    private String tokenType;
    private String role;
    private DeliveryPartnerProfileResponse partnerProfile;
    private Integer activeAssignedOrdersCount;
}