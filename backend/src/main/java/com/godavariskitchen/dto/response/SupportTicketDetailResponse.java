package com.godavariskitchen.dto.response;

import java.util.List;

import com.godavariskitchen.entity.SupportTicket;
import com.godavariskitchen.entity.SupportTicketMessage;

public class SupportTicketDetailResponse {
    private SupportTicket ticket;
    private List<SupportTicketMessage> conversationHistory;

    public SupportTicketDetailResponse(SupportTicket ticket, List<SupportTicketMessage> conversationHistory) {
        this.ticket = ticket;
        this.conversationHistory = conversationHistory;
    }

    public SupportTicket getTicket() { return ticket; }
    public List<SupportTicketMessage> getConversationHistory() { return conversationHistory; }
}