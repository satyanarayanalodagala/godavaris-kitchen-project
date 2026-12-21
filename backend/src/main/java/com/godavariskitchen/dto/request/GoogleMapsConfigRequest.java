package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.Max;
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
public class GoogleMapsConfigRequest {

    @NotNull
    private Boolean googleMapsEnabled;

    @Size(max = 255)
    private String googleMapsApiKey;

    @NotNull
    @Min(1)
    @Max(22)
    private Integer defaultMapZoom;
}