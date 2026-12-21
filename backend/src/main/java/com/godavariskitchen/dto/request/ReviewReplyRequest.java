
package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewReplyRequest {

    @NotBlank(message = "Reply cannot be empty")
    @Size(max = 1000, message = "Reply cannot exceed 1000 characters")
    private String reply;
}
