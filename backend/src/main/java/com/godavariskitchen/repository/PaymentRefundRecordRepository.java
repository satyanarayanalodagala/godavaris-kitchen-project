package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.PaymentRefundRecord;

@Repository
public interface PaymentRefundRecordRepository extends JpaRepository<PaymentRefundRecord, Long> {

    List<PaymentRefundRecord> findByPaymentTransactionIdOrderByCreatedAtDesc(Long paymentTransactionId);
}