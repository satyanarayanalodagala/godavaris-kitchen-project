package com.godavariskitchen.dto.response;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChefProfileResponse {

    private Long id;
    private String name;
    private String roleTitle;
    private String specialty;
    private String bio;
    private Integer yearsOfExperience;
    private String photoUrl;
    private Integer displayOrder;
    private Boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}