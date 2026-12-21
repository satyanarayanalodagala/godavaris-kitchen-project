
package com.godavariskitchen.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceHistoryRequest {

    // ==========================================
    // OPTIONAL STATUS FILTER
    // ==========================================

    private String status;
}

