package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.SystemSettingCategory;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemSettingResponse {
    private Long id;
    private String settingKey;
    private String settingValue;
    private SystemSettingCategory category;
    private String description;
    private LocalDateTime updatedAt;
}