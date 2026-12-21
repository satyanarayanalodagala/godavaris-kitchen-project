package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.PaymentHistory;
import com.godavariskitchen.enums.PaymentHistoryStatus;

@Repository
public interface PaymentHistoryRepository
        extends JpaRepository<PaymentHistory, Long> {

    // ==========================================
    // CUSTOMER PAYMENT HISTORY
    // ==========================================

    List<PaymentHistory> findByCustomerIdOrderByPaymentDateDesc(
            Long customerId
    );

    // ==========================================
    // SINGLE PAYMENT FOR CUSTOMER
    // ==========================================

    Optional<PaymentHistory> findByIdAndCustomerId(
            Long paymentId,
            Long customerId
    );

    // ==========================================
    // PAYMENT HISTORY BY STATUS
    // ==========================================

    List<PaymentHistory> findByCustomerIdAndStatusOrderByPaymentDateDesc(
            Long customerId,
            PaymentHistoryStatus status
    );

    // ==========================================
    // PAYMENT COUNTS
    // ==========================================

    long countByCustomerId(Long customerId);

    long countByCustomerIdAndStatus(
            Long customerId,
            PaymentHistoryStatus status
    );

    // ==========================================
    // RECENT PAYMENTS
    // ==========================================

    List<PaymentHistory> findTop5ByCustomerIdOrderByPaymentDateDesc(
            Long customerId
    );
}