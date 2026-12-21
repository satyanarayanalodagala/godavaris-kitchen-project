package com.godavariskitchen.dto.request;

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
public class GeneralSettingsRequest {

    @NotBlank
    @Size(max = 150)
    private String siteName;

    @NotBlank
    @Size(max = 80)
    private String timezone;

    @NotBlank
    @Size(max = 10)
    private String defaultCurrency;

    @NotNull
    private Boolean maintenanceMode;
}