
package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.PaymentTransaction;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.PaymentStatus;

@Repository
public interface PaymentTransactionRepository
        extends JpaRepository<PaymentTransaction, Long> {

    Optional<PaymentTransaction> findByInternalTransactionRef(
            String internalTransactionRef);

    Optional<PaymentTransaction> findByRazorpayOrderId(
            String razorpayOrderId);

    Optional<PaymentTransaction> findByInvoiceNumber(
            String invoiceNumber);

    // Secure customer ownership lookup
    Optional<PaymentTransaction> findByIdAndCustomerId(
            Long id,
            Long customerId);

    List<PaymentTransaction> findByCustomerIdOrderByCreatedAtDesc(
            Long customerId);

    List<PaymentTransaction> findByCustomerIdAndStatusOrderByCreatedAtDesc(
            Long customerId,
            PaymentStatus status);

    List<PaymentTransaction> findByOrderTypeAndReferenceOrderIdOrderByCreatedAtDesc(
            PaymentOrderType orderType,
            Long referenceOrderId);
}
