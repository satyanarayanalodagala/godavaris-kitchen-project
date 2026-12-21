package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignDriverRequest {

    @NotNull(message = "Driver ID is required")
    private Long driverId;

    @NotBlank(message = "Driver name is required")
    private String driverName;

    @NotBlank(message = "Driver phone is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Driver phone must be a valid 10-digit Indian mobile number")
    private String driverPhone;

    @NotBlank(message = "Vehicle registration number is required")
    private String vehicleNumber;

    private Double startLatitude;

    private Double startLongitude;
}