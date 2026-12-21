package com.godavariskitchen.dto.response;

import java.util.List;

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
public class CartValidationResponse {

    private Boolean isValid;
    private Boolean canProceedToCheckout;
    private Integer totalActiveItems;
    private List<CartIssueResponse> itemIssues;
    private Boolean couponValid;
    private String couponCode;
    private String couponIssue;
}