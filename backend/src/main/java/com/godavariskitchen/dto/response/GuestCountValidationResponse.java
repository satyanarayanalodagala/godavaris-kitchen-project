package com.godavariskitchen.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GuestCountValidationResponse {

    private int adults;
    private int children;
    private int totalGuests;
    private boolean valid;
    private boolean requiresBanquetInquiry; // true if totalGuests > 20
    private boolean highChairRecommended;   // true if children > 0
    private String policyMessage;
}