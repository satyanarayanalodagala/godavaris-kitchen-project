package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.AdminPermissionModule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminPermissionRequest {

    @NotBlank(message = "Permission code is required")
    @Size(max = 100, message = "Permission code must not exceed 100 characters")
    private String code;

    @NotNull(message = "Permission module is required")
    private AdminPermissionModule moduleName;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    private String description;
}