package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.SystemSettingCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemSettingRequest {

    @NotBlank(message = "Setting key is required")
    @Size(max = 100)
    private String settingKey;

    @NotBlank(message = "Setting value is required")
    @Size(max = 500)
    private String settingValue;

    @NotNull(message = "Setting category is required")
    private SystemSettingCategory category;

    @Size(max = 255)
    private String description;
}