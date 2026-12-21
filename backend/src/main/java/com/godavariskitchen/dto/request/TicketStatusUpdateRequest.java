package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.TicketStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TicketStatusUpdateRequest {

    @NotNull(message = "Ticket status is required")
    private TicketStatus status;

    private String assignedTo;
    private String resolutionNotes;
}