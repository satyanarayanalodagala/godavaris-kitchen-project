package com.godavariskitchen.dto.response;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminRoleResponse {
    private Long id;
    private String name;
    private String description;
    private boolean active;
    private List<String> permissionCodes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}