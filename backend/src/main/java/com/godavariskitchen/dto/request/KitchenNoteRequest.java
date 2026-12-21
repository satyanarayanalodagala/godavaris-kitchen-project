package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class KitchenNoteRequest {

    @NotBlank(message = "note is required")
    private String note;

    private Boolean appendToExisting;
    private String addedBy;
}