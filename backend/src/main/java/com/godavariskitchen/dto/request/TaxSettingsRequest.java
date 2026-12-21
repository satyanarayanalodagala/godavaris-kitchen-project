package com.godavariskitchen.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxSettingsRequest {

    @NotNull
    @DecimalMin("0.00")
    @DecimalMax("100.00")
    private BigDecimal cgstPercentage;

    @NotNull
    @DecimalMin("0.00")
    @DecimalMax("100.00")
    private BigDecimal sgstPercentage;

    @DecimalMin("0.00")
    @DecimalMax("100.00")
    private BigDecimal serviceChargePercentage;

    @DecimalMin("0.00")
    @DecimalMax("100.00")
    private BigDecimal packagingTaxPercentage;
}