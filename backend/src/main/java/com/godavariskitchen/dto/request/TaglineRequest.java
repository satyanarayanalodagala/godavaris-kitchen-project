package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaglineRequest {

    @NotBlank(message = "Tagline text is required")
    @Size(max = 255, message = "Tagline cannot exceed 255 characters")
    private String text;

    private Boolean active;
}