
package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.InvoiceHistoryRequest;
import com.godavariskitchen.dto.response.InvoiceHistoryResponse;
import com.godavariskitchen.entity.Order;

public interface InvoiceHistoryService {

    // ==========================================
    // GET CUSTOMER INVOICE HISTORY
    // ==========================================

    List<InvoiceHistoryResponse> getInvoiceHistory(
            Long customerId,
            InvoiceHistoryRequest request
    );

    // ==========================================
    // GET SINGLE INVOICE
    // ==========================================

    InvoiceHistoryResponse getInvoiceById(
            Long customerId,
            Long invoiceId
    );

    // ==========================================
    // CREATE INVOICE FROM ORDER
    // ==========================================

    InvoiceHistoryResponse createInvoice(
            Order order
    );
}

