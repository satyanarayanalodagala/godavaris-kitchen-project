package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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
public class ApplicationConfigRequest {

    @NotBlank
    @Size(max = 30)
    private String minSupportedAndroidVersion;

    @NotBlank
    @Size(max = 30)
    private String minSupportedIosVersion;

    @NotNull
    private Boolean forceUpdate;

    @NotNull
    @Min(10)
    private Integer otpExpirySeconds;

    @NotNull
    @Min(1)
    private Integer sessionTimeoutMinutes;
}