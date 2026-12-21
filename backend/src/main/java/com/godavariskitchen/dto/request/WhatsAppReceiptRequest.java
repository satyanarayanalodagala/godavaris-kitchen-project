package com.godavariskitchen.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WhatsAppReceiptRequest {

    // Optional override phone; defaults to customerPhone on the transaction
    private String overridePhoneNumber;
}