package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryConfirmationRequest {

    @Size(max = 300, message = "Doorstep photo URL must not exceed 300 characters")
    private String doorstepPhotoUrl;

    @Size(max = 300, message = "Confirmation note must not exceed 300 characters")
    private String confirmationNote;
}