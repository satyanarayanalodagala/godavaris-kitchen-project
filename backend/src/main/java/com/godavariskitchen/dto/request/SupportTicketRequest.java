package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.TicketPriority;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SupportTicketRequest {

    @NotBlank(message = "Customer name is required")
    private String customerName;

    @NotBlank(message = "Customer email is required")
    @Email(message = "Provide a valid email")
    private String customerEmail;

    private String customerPhone;
    private Long referenceOrderId;

    @NotBlank(message = "Subject is required")
    private String subject;

    @NotBlank(message = "Description is required")
    private String description;

    private TicketPriority priority;
    private String assignedTo;
}