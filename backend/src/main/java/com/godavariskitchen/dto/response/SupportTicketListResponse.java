package com.godavariskitchen.dto.response;

import java.util.List;

import com.godavariskitchen.entity.SupportTicket;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportTicketListResponse {
    private long openCount;
    private long inProgressCount;
    private long resolvedCount;
    private int totalMatchingTickets;
    private List<SupportTicket> tickets;
}