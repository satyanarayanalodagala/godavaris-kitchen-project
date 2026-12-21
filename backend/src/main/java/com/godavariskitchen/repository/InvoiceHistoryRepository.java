
package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.InvoiceHistory;
import com.godavariskitchen.enums.InvoiceStatus;

@Repository
public interface InvoiceHistoryRepository
        extends JpaRepository<InvoiceHistory, Long> {

    // ==========================================
    // CUSTOMER INVOICE HISTORY
    // ==========================================

    List<InvoiceHistory> findByCustomerIdOrderByInvoiceDateDesc(
            Long customerId
    );

    // ==========================================
    // SINGLE INVOICE FOR CUSTOMER
    // ==========================================

    Optional<InvoiceHistory> findByIdAndCustomerId(
            Long invoiceId,
            Long customerId
    );

    // ==========================================
    // FIND INVOICE BY ORDER
    // ==========================================

    Optional<InvoiceHistory> findByOrderId(
            Long orderId
    );

    // ==========================================
    // INVOICE HISTORY BY STATUS
    // ==========================================

    List<InvoiceHistory> findByCustomerIdAndStatusOrderByInvoiceDateDesc(
            Long customerId,
            InvoiceStatus status
    );

    // ==========================================
    // INVOICE COUNTS
    // ==========================================

    long countByCustomerId(
            Long customerId
    );

    long countByCustomerIdAndStatus(
            Long customerId,
            InvoiceStatus status
    );

    // ==========================================
    // RECENT INVOICES
    // ==========================================

    List<InvoiceHistory> findTop5ByCustomerIdOrderByInvoiceDateDesc(
            Long customerId
    );
}

