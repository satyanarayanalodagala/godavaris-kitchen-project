
package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WhyChooseUsRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 150, message = "Title must not exceed 150 characters")
    private String title;

    @NotBlank(message = "Description is required")
    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @Size(max = 100, message = "Icon must not exceed 100 characters")
    private String icon;

    @NotNull(message = "Active status is required")
    private Boolean active = true;

    @NotNull(message = "Display order is required")
    private Integer displayOrder = 0;
}
