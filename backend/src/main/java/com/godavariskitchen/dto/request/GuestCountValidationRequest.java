package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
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
public class GuestCountValidationRequest {

    @NotNull(message = "Adult guest count is required")
    @Min(value = 1, message = "At least 1 adult guest is required")
    @Max(value = 50, message = "Guest count exceeds system limit")
    private Integer adults;

    @Min(value = 0, message = "Children count cannot be negative")
    private Integer children;
}