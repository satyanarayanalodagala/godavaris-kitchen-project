package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;

public class TicketReplyRequest {

    @NotBlank(message = "Reply message is required")
    private String message;

    private boolean internalNote = false;

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public boolean isInternalNote() { return internalNote; }
    public void setInternalNote(boolean internalNote) { this.internalNote = internalNote; }
}