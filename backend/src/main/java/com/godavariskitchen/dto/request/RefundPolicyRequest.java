package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.RefundProcessingMode;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefundPolicyRequest {

    @NotNull
    private Boolean refundEnabled;

    @NotNull
    private RefundProcessingMode refundProcessingMode;

    @NotNull
    @Min(0)
    private Integer refundProcessingDays;

    @Size(max = 2000)
    private String refundPolicyText;
}