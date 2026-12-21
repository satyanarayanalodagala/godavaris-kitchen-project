package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.TicketCategory;
import com.godavariskitchen.enums.TicketPriority;

import jakarta.validation.constraints.NotBlank;

public class CreateSupportTicketRequest {

    @NotBlank(message = "Subject is required")
    private String subject;

    @NotBlank(message = "Description is required")
    private String description;

    private TicketCategory category = TicketCategory.OTHER;
    private TicketPriority priority = TicketPriority.MEDIUM;
    private Long orderId;
    private Boolean whatsappUpdatesEnabled = true;
    private Boolean emailUpdatesEnabled = true;

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public TicketCategory getCategory() { return category; }
    public void setCategory(TicketCategory category) { this.category = category; }

    public TicketPriority getPriority() { return priority; }
    public void setPriority(TicketPriority priority) { this.priority = priority; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public Boolean getWhatsappUpdatesEnabled() { return whatsappUpdatesEnabled; }
    public void setWhatsappUpdatesEnabled(Boolean whatsappUpdatesEnabled) { this.whatsappUpdatesEnabled = whatsappUpdatesEnabled; }

    public Boolean getEmailUpdatesEnabled() { return emailUpdatesEnabled; }
    public void setEmailUpdatesEnabled(Boolean emailUpdatesEnabled) { this.emailUpdatesEnabled = emailUpdatesEnabled; }
}