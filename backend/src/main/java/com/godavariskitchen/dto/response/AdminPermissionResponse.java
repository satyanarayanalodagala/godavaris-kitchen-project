package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.AdminPermissionModule;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminPermissionResponse {
    private Long id;
    private String code;
    private AdminPermissionModule moduleName;
    private String description;
    private LocalDateTime createdAt;
}