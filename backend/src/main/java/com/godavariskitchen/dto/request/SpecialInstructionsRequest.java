package com.godavariskitchen.dto.request;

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
public class SpecialInstructionsRequest {

    @Size(max = 255, message = "Cooking instructions cannot exceed 255 characters")
    private String cookingInstructions;

    @Size(max = 255, message = "Delivery instructions cannot exceed 255 characters")
    private String deliveryInstructions;
}