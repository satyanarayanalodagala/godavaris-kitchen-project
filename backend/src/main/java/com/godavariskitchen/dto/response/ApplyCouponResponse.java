
package com.godavariskitchen.dto.response;

import java.math.BigDecimal;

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
public class ApplyCouponResponse {

    private Long couponId;

    private String couponCode;

    private String discountType;

    private BigDecimal discountValue;

    private BigDecimal subtotal;

    private BigDecimal discountAmount;

    private BigDecimal finalAmount;
}
