package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.CreatePaymentOrderRequest;
import com.godavariskitchen.dto.request.PartialPaymentRequest;
import com.godavariskitchen.dto.request.PaymentRetryRequest;
import com.godavariskitchen.dto.request.RecordFailedPaymentRequest;
import com.godavariskitchen.dto.request.RefundPaymentRequest;
import com.godavariskitchen.dto.request.VerifyPaymentRequest;
import com.godavariskitchen.dto.request.WhatsAppReceiptRequest;
import com.godavariskitchen.dto.response.PaymentNotificationResponse;
import com.godavariskitchen.dto.response.PaymentStatusResponse;
import com.godavariskitchen.dto.response.PaymentTransactionResponse;
import com.godavariskitchen.dto.response.SignatureVerificationResponse;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.PaymentStatus;

public interface PaymentManagementService {

    // #134 Razorpay Integration & #135 Online Payment & #136 Partial Payment
    PaymentTransactionResponse initiatePaymentOrder(CreatePaymentOrderRequest request);

    // #136 Partial Payment (Additional Installment / Balance Settlement)
    PaymentTransactionResponse recordPartialInstallment(Long paymentId, PartialPaymentRequest request);

    // #137 Payment Verification & #148 Secure Signature Verification (HMAC-SHA256)
    SignatureVerificationResponse verifyPaymentSignature(VerifyPaymentRequest request);

    // #148 Webhook Signature Verification (X-Razorpay-Signature)
    SignatureVerificationResponse verifyWebhookSignature(String rawPayload, String webhookSignature);

    // #138 Payment Retry
    PaymentTransactionResponse retryFailedPayment(Long paymentId, PaymentRetryRequest request);

    // #139 Refund (Full or Partial)
    PaymentTransactionResponse processRefund(Long paymentId, RefundPaymentRequest request);

    // #140 Payment History
    List<PaymentTransactionResponse> getCustomerPaymentHistory(Long customerId, PaymentStatus status);

    List<PaymentTransactionResponse> getOrderPayments(PaymentOrderType orderType, Long referenceOrderId);

    // #141 Payment Status
    PaymentStatusResponse getPaymentStatus(Long paymentId);

    // #142 Failed Payment Handling
    PaymentTransactionResponse recordFailedPayment(Long paymentId, RecordFailedPaymentRequest request);

    // #143 Transaction Details
    PaymentTransactionResponse getTransactionDetails(Long paymentId);

    PaymentTransactionResponse getTransactionByRef(String transactionRef);

    // #144 PDF Invoice (Binary PDF bytes)
    byte[] generateTaxInvoicePdf(Long paymentId);

    // #145 Email Invoice (Sends PDF Invoice via SMTP)
    PaymentNotificationResponse sendEmailInvoice(Long paymentId);

    // #146 WhatsApp Confirmation
    PaymentNotificationResponse sendWhatsAppConfirmation(Long paymentId, WhatsAppReceiptRequest request);

    // #147 Receipt Download (Binary PDF bytes)
    byte[] generatePaymentReceiptPdf(Long paymentId);
}