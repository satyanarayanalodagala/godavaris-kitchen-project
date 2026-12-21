package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChefProfileRequest {

    @NotBlank(message = "Chef name is required")
    private String name;

    @NotBlank(message = "Chef role title is required")
    private String roleTitle;

    private String specialty;
    private String bio;
    private Integer yearsOfExperience;
    private String photoUrl;
    private Integer displayOrder;
    private Boolean active;
}