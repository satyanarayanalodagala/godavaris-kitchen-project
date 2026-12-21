
package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.PaymentAttempt;

@Repository
public interface PaymentAttemptRepository
        extends JpaRepository<PaymentAttempt, Long> {

    // Retrieve all attempts for a payment transaction.
    List<PaymentAttempt> findByPaymentTransaction_IdOrderByAttemptNumberAsc(
            Long paymentTransactionId
    );

    // Find a particular attempt using its Razorpay order ID.
    Optional<PaymentAttempt> findByRazorpayOrderId(String razorpayOrderId);

    // Check whether a Razorpay order ID is already recorded.
    boolean existsByRazorpayOrderId(String razorpayOrderId);

    // Find the most recent attempt for a payment transaction.
    Optional<PaymentAttempt>
        findTopByPaymentTransaction_IdOrderByAttemptNumberDesc(
            Long paymentTransactionId
        );

    // Count the number of attempts for a transaction.
    long countByPaymentTransaction_Id(Long paymentTransactionId);
}
