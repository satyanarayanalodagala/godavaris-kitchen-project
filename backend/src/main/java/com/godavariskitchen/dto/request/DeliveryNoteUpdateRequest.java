package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DeliveryNoteUpdateRequest {

    @NotBlank(message = "Delivery note cannot be blank")
    private String note;

    private Boolean appendToExisting = true;
}