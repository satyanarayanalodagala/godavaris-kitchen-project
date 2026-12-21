package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ThemeSettingsRequest {

    @NotBlank
    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Primary color must be a valid hex code (e.g. #1B365D)")
    private String primaryColorHex;

    @NotBlank
    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Secondary color must be a valid hex code (e.g. #1F6E8C)")
    private String secondaryColorHex;

    @Size(max = 500)
    private String logoUrl;

    @NotNull
    private Boolean darkModeEnabled;
}