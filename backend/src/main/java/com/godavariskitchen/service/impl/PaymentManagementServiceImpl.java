package com.godavariskitchen.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import com.godavariskitchen.dto.request.CreatePaymentOrderRequest;
import com.godavariskitchen.dto.request.PartialPaymentRequest;
import com.godavariskitchen.dto.request.PaymentRetryRequest;
import com.godavariskitchen.dto.request.RecordFailedPaymentRequest;
import com.godavariskitchen.dto.request.RefundPaymentRequest;
import com.godavariskitchen.dto.request.VerifyPaymentRequest;
import com.godavariskitchen.dto.request.WhatsAppReceiptRequest;
import com.godavariskitchen.dto.response.PaymentInstallmentResponse;
import com.godavariskitchen.dto.response.PaymentNotificationResponse;
import com.godavariskitchen.dto.response.PaymentRefundResponse;
import com.godavariskitchen.dto.response.PaymentStatusResponse;
import com.godavariskitchen.dto.response.PaymentTransactionResponse;
import com.godavariskitchen.dto.response.SignatureVerificationResponse;
import com.godavariskitchen.entity.PaymentAttempt;
import com.godavariskitchen.entity.PaymentInstallment;
import com.godavariskitchen.entity.PaymentRefundRecord;
import com.godavariskitchen.entity.PaymentTransaction;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.enums.PaymentMode;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.PaymentStatus;
import com.godavariskitchen.enums.RefundStatus;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.PaymentAttemptRepository;
import com.godavariskitchen.repository.PaymentTransactionRepository;
import com.godavariskitchen.service.PaymentManagementService;
import com.godavariskitchen.util.CheckoutAdvancePolicy;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.Refund;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentManagementServiceImpl implements PaymentManagementService {

    private static final BigDecimal CGST_RATE = new BigDecimal("0.025");
    private static final BigDecimal SGST_RATE = new BigDecimal("0.025");
    private static final DateTimeFormatter INDIAN_12HR_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm:ss a", java.util.Locale.ENGLISH);

    private final PaymentTransactionRepository paymentRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;
    private final PaymentPdfGeneratorService pdfGeneratorService;
    private final JavaMailSender mailSender;
    private final jakarta.persistence.EntityManager entityManager;

    @Value("${razorpay.key.id:}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret:}")
    private String razorpayKeySecret;

    @Value("${razorpay.webhook.secret:}")
    private String razorpayWebhookSecret;

    @Value("${razorpay.merchant.name:Godavari's Kitchen}")
    private String merchantName;

    @Value("${payment.email.enabled:false}")
    private boolean emailEnabled;

    @Value("${spring.mail.username:godavariskitchenofficial@gmail.com}")
    private String senderEmail;

    @Value("${whatsapp.api.enabled:false}")
    private boolean whatsappEnabled;

    @Value("${whatsapp.api.url:https://graph.facebook.com/v21.0}")
    private String whatsappApiUrl;

    @Value("${whatsapp.phone.number.id:sandbox_phone_id}")
    private String whatsappPhoneNumberId;

    @Value("${whatsapp.access.token:sandbox_token}")
    private String whatsappAccessToken;

    // ==========================================
    // #134 RAZORPAY INTEGRATION, #135 ONLINE PAYMENT & #136 PARTIAL PAYMENT
    // ==========================================
    @Override
    @Transactional
    public PaymentTransactionResponse initiatePaymentOrder(CreatePaymentOrderRequest request) {
        com.godavariskitchen.security.CustomerScope.requireOwner(request.getCustomerId());

        // The actual multi-item cart checkout belongs to the orders table.
        // Keep its payment reference separate from the legacy order_online table.
        if (request.getOrderType() == PaymentOrderType.CHECKOUT_ORDER) {
            return initiateCheckoutAdvance(request);
        }

        com.godavariskitchen.entity.DineInOrder dining = null;
        if (request.getOrderType() == PaymentOrderType.DINE_IN_TABLE) {
            dining = lockDining(request.getReferenceOrderId());
            com.godavariskitchen.security.CustomerScope.requireOwner(dining.getCustomerId());
            if (!java.util.Objects.equals(dining.getCustomerId(), request.getCustomerId())) {
                throw new IllegalArgumentException("Payment must belong to the dining customer.");
            }
            validateDiningForPayment(dining);
            if (!isRazorpayPaymentMode(request.getPaymentMode()) && request.getPaymentMode() != PaymentMode.SPLIT_PARTIAL) {
                throw new IllegalArgumentException("Use verified Razorpay checkout for online dining payments.");
            }
            var existing = paymentRepository.findByOrderTypeAndReferenceOrderIdOrderByCreatedAtDesc(
                    PaymentOrderType.DINE_IN_TABLE, dining.getId());
            if (existing.size() > 1) throw new IllegalStateException("Multiple payment records require staff reconciliation.");
            if (!existing.isEmpty()) {
                PaymentTransaction prior = existing.get(0);
                entityManager.refresh(prior, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
                if (!java.util.Objects.equals(prior.getCustomerId(), dining.getCustomerId())
                        || prior.getTotalOrderAmount().compareTo(dining.getGrandTotalAmount()) != 0
                        || prior.getTotalRefundedAmount().signum() > 0) {
                    throw new IllegalStateException("Payment ledger requires staff reconciliation.");
                }
                return resumeDining(prior, dining, request.getPaymentMode());
            }
            if (dining.getRemainingBalanceAmount().compareTo(dining.getGrandTotalAmount()) != 0) {
                throw new IllegalStateException("Existing payment must be reconciled before initiating checkout.");
            }
        }
        BigDecimal taxable = dining == null ? request.getTaxableAmount().setScale(2, RoundingMode.HALF_UP)
                : dining.getSubtotalAmount();
        BigDecimal cgst = dining == null ? taxable.multiply(CGST_RATE).setScale(2, RoundingMode.HALF_UP) : dining.getCgstAmount();
        BigDecimal sgst = dining == null ? taxable.multiply(SGST_RATE).setScale(2, RoundingMode.HALF_UP) : dining.getSgstAmount();
        BigDecimal grandTotal = taxable.add(cgst).add(sgst).setScale(2, RoundingMode.HALF_UP);

        boolean allowPartial = Boolean.TRUE.equals(request.getAllowPartialPayment())
                || request.getPaymentMode() == PaymentMode.SPLIT_PARTIAL;

        BigDecimal targetChargeNow = grandTotal;
        if (allowPartial && request.getInitialPayAmount() != null) {
            if (request.getInitialPayAmount().compareTo(grandTotal) > 0) {
                throw new IllegalArgumentException("Initial payment amount cannot exceed grand total ₹" + grandTotal);
            }
            targetChargeNow = request.getInitialPayAmount().setScale(2, RoundingMode.HALF_UP);
        }

        if (dining != null) {
            BigDecimal required = dining.getRequiredAdvanceAmount();
            if (Boolean.TRUE.equals(dining.getPreOrder()) && required != null && required.signum() > 0) {
                allowPartial = true;
                targetChargeNow = required;
            } else {
                if (dining.getStatus() != com.godavariskitchen.enums.DineInOrderStatus.SERVED) {
                    throw new IllegalStateException("Full dining settlement is available after service.");
                }
                allowPartial = false;
                targetChargeNow = grandTotal;
            }
        }

        String dateStamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String shortUid = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String internalRef = "GK-TXN-" + dateStamp + "-" + shortUid;
        String invoiceNo = "INV-GK-" + dateStamp + "-" + shortUid;

        // Instant offline/wallet capture if STORE_WALLET or CASH_ON_DELIVERY
        boolean instantOffline = request.getPaymentMode() == PaymentMode.STORE_WALLET
                || request.getPaymentMode() == PaymentMode.CASH_ON_DELIVERY;

        if (instantOffline) {
            // The customer must never be able to mark an unpaid offline transaction as captured.
            com.godavariskitchen.security.CustomerScope.requireStaff();
        }
        String gatewayMode = getGatewayMode();
        String rzpOrderId = instantOffline
                ? null
                : createGatewayOrder(targetChargeNow, internalRef, request.getOrderType(), request.getReferenceOrderId());

        BigDecimal initialPaid = instantOffline ? targetChargeNow : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal balanceDue = grandTotal.subtract(initialPaid).setScale(2, RoundingMode.HALF_UP);

        PaymentStatus initialStatus;
        if (instantOffline) {
            initialStatus = balanceDue.compareTo(BigDecimal.ZERO) == 0 ? PaymentStatus.CAPTURED : PaymentStatus.PARTIALLY_PAID;
        } else {
            initialStatus = PaymentStatus.CREATED;
        }

        LocalDateTime now = LocalDateTime.now();
        PaymentTransaction tx = PaymentTransaction.builder()
                .internalTransactionRef(internalRef)
                .invoiceNumber(invoiceNo)
                .receiptNumber(initialPaid.compareTo(BigDecimal.ZERO) > 0 ? "RCPT-" + dateStamp + "-" + shortUid : null)
                .customerId(request.getCustomerId())
                .customerName(request.getCustomerName().trim())
                .customerEmail(request.getCustomerEmail().trim())
                .customerPhone(request.getCustomerPhone().trim())
                .orderType(request.getOrderType())
                .referenceOrderId(request.getReferenceOrderId())
                .paymentMode(request.getPaymentMode())
                .status(initialStatus)
                .currency("INR")
                .taxableAmount(taxable)
                .cgstAmount(cgst)
                .sgstAmount(sgst)
                .totalOrderAmount(grandTotal)
                .amountPaid(initialPaid)
                .balanceDue(balanceDue)
                .totalRefundedAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                .partialPaymentAllowed(allowPartial)
                .razorpayOrderId(rzpOrderId)
                .signatureVerified(instantOffline)
                .gatewayMode(instantOffline ? "INTERNAL_LEDGER" : gatewayMode)
                .retryCount(0)
                .emailInvoiceSent(false)
                .whatsappConfirmationSent(false)
                .paidAt(instantOffline ? now : null)
                .build();

        if (instantOffline) {
            tx.addInstallment(PaymentInstallment.builder()
                    .installmentNumber(1)
                    .amount(initialPaid)
                    .paymentMode(request.getPaymentMode())
                    .status(PaymentStatus.CAPTURED)
                    .note(request.getNotes() != null ? request.getNotes() : "Initial " + request.getPaymentMode() + " settlement")
                    .paidAt(now)
                    .build());
        }

        // Keep the initial Razorpay order as attempt #1. Offline payments do not
        // create gateway attempts.
        if (!instantOffline && rzpOrderId != null) {
            tx.addAttempt(PaymentAttempt.builder()
                    .attemptNumber(1)
                    .razorpayOrderId(rzpOrderId)
                    .paymentMode(request.getPaymentMode())
                    .amount(targetChargeNow)
                    .status(PaymentStatus.CREATED)
                    .signatureVerified(false)
                    .build());
        }

        PaymentTransaction saved = paymentRepository.save(tx);
        String msg = instantOffline
                ? String.format("Payment of ₹%.2f recorded via %s. Balance due: ₹%.2f.", initialPaid, request.getPaymentMode(), balanceDue)
                : String.format("Razorpay order %s created for ₹%.2f (%s). Complete checkout and verify HMAC-SHA256 signature.",
                        rzpOrderId, targetChargeNow, gatewayMode);

        return mapToResponse(saved, msg);
    }

    // ==========================================
    // #136 PARTIAL PAYMENT (INSTALLMENT / SPLIT BALANCE)
    // ==========================================
    @Override
    @Transactional
    public PaymentTransactionResponse recordPartialInstallment(Long paymentId, PartialPaymentRequest request) {
        PaymentTransaction tx = findById(paymentId);

        if (tx.getOrderType() == PaymentOrderType.CHECKOUT_ORDER) {
            return recordCheckoutCashBalance(tx, request);
        }

        if (tx.getOrderType() == PaymentOrderType.DINE_IN_TABLE) {
            throw new IllegalArgumentException("Use dining payment checkout or staff cash settlement.");
        }
        com.godavariskitchen.security.CustomerScope.requireStaff();

        if (!Boolean.TRUE.equals(tx.getPartialPaymentAllowed())) {
            throw new IllegalArgumentException("Partial/split payments are not enabled for transaction " + tx.getInternalTransactionRef());
        }

        if (tx.getStatus() == PaymentStatus.CAPTURED || tx.getStatus() == PaymentStatus.REFUNDED) {
            throw new IllegalArgumentException("Cannot add installment to a transaction in " + tx.getStatus() + " status");
        }

        BigDecimal installment = request.getInstallmentAmount().setScale(2, RoundingMode.HALF_UP);
        if (installment.compareTo(tx.getBalanceDue()) > 0) {
            throw new IllegalArgumentException(String.format(
                    "Installment ₹%.2f exceeds remaining balance due ₹%.2f", installment, tx.getBalanceDue()));
        }

        // If Razorpay payment ID & signature provided, verify HMAC-SHA256 before capturing installment
        if (request.getRazorpayPaymentId() != null && !request.getRazorpayPaymentId().isBlank()) {
            if (request.getRazorpaySignature() == null || request.getRazorpaySignature().isBlank()) {
                throw new IllegalArgumentException("Razorpay signature is required when verifying a Razorpay installment");
            }
            boolean valid = verifyHmacSha256(tx.getRazorpayOrderId(), request.getRazorpayPaymentId().trim(), request.getRazorpaySignature().trim());
            if (!valid) {
                throw new SecurityException("Invalid HMAC-SHA256 signature for partial payment installment");
            }
            tx.setRazorpayPaymentId(request.getRazorpayPaymentId().trim());
            tx.setRazorpaySignature(request.getRazorpaySignature().trim());
            tx.setSignatureVerified(true);
        }

        LocalDateTime now = LocalDateTime.now();
        int nextInstallmentNo = tx.getInstallments().size() + 1;

        tx.addInstallment(PaymentInstallment.builder()
                .installmentNumber(nextInstallmentNo)
                .amount(installment)
                .paymentMode(request.getPaymentMode())
                .status(PaymentStatus.CAPTURED)
                .razorpayOrderId(tx.getRazorpayOrderId())
                .razorpayPaymentId(request.getRazorpayPaymentId())
                .note(request.getNote() != null ? request.getNote() : "Installment #" + nextInstallmentNo)
                .paidAt(now)
                .build());

        BigDecimal newPaid = tx.getAmountPaid().add(installment).setScale(2, RoundingMode.HALF_UP);
        BigDecimal newBalance = tx.getTotalOrderAmount().subtract(newPaid).setScale(2, RoundingMode.HALF_UP);

        tx.setAmountPaid(newPaid);
        tx.setBalanceDue(newBalance);
        if (request.getUpiVpaOrCardLast4() != null) {
            tx.setUpiVpaOrCardLast4(request.getUpiVpaOrCardLast4().trim());
        }

        if (newBalance.compareTo(BigDecimal.ZERO) == 0) {
            tx.setStatus(PaymentStatus.CAPTURED);
            tx.setPaidAt(now);
            if (tx.getReceiptNumber() == null) {
                tx.setReceiptNumber("RCPT-" + now.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-"
                        + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            }
        } else {
            tx.setStatus(PaymentStatus.PARTIALLY_PAID);
            if (tx.getReceiptNumber() == null) {
                tx.setReceiptNumber("RCPT-PART-" + now.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-"
                        + UUID.randomUUID().toString().substring(0, 5).toUpperCase());
            }
        }

        PaymentTransaction saved = paymentRepository.save(tx);
        String msg = String.format("Installment #%d of ₹%.2f captured via %s. Total Paid: ₹%.2f | Balance Due: ₹%.2f.",
                nextInstallmentNo, installment, request.getPaymentMode(), newPaid, newBalance);

        return mapToResponse(saved, msg);
    }

    // ==========================================
    // #137 PAYMENT VERIFICATION & #148 SECURE SIGNATURE VERIFICATION
    // ==========================================
    @Override
    @Transactional
    public SignatureVerificationResponse verifyPaymentSignature(VerifyPaymentRequest request) {
        String orderId = request.getRazorpayOrderId().trim();
        PaymentAttempt attempt = paymentAttemptRepository.findByRazorpayOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No payment attempt found for Razorpay Order ID: " + orderId));
        PaymentTransaction tx = attempt.getPaymentTransaction();
        com.godavariskitchen.security.CustomerScope.requireOwner(tx.getCustomerId());
        lockCallback(tx, attempt);

        String paymentId = request.getRazorpayPaymentId().trim();
        String signature = request.getRazorpaySignature().trim();
        boolean isValid = verifyHmacSha256(orderId, paymentId, signature);
        if (attempt.getStatus() == PaymentStatus.CAPTURED && isValid
                && paymentId.equals(attempt.getRazorpayPaymentId())) {
            return SignatureVerificationResponse.builder().paymentId(tx.getId())
                    .internalTransactionRef(tx.getInternalTransactionRef()).razorpayOrderId(orderId)
                    .razorpayPaymentId(paymentId).algorithm("HmacSHA256").signatureValid(true)
                    .updatedStatus(tx.getStatus()).receiptNumber(tx.getReceiptNumber())
                    .verifiedAt(LocalDateTime.now()).securityMessage("Payment already verified.").build();
        }
        if (tx.getStatus() == PaymentStatus.CAPTURED || attempt.getStatus() == PaymentStatus.CAPTURED) {
            throw new IllegalStateException("Payment already captured.");
        }
        LocalDateTime now = LocalDateTime.now();

        if (!isValid) {
            return SignatureVerificationResponse.builder()
                    .paymentId(tx.getId())
                    .internalTransactionRef(tx.getInternalTransactionRef())
                    .razorpayOrderId(orderId)
                    .razorpayPaymentId(paymentId)
                    .algorithm("HmacSHA256")
                    .signatureValid(false)
                    .updatedStatus(tx.getStatus())
                    .verifiedAt(now)
                    .securityMessage("SECURITY ALERT: Razorpay signature mismatch. Payment rejected.")
                    .build();
        }

        requireCapturedGatewayPayment(orderId, paymentId, attempt.getAmount());
        requireCaptureFits(tx, attempt.getAmount());
        attempt.setRazorpayPaymentId(paymentId);
        attempt.setRazorpaySignature(signature);
        attempt.setSignatureVerified(true);
        attempt.setStatus(PaymentStatus.CAPTURED);
        attempt.setCompletedAt(now);

        tx.setRazorpayOrderId(orderId);
        tx.setRazorpayPaymentId(paymentId);
        tx.setRazorpaySignature(signature);
        tx.setSignatureVerified(true);
        tx.setFailureCode(null);
        tx.setFailureReason(null);
        if (request.getUpiVpaOrCardLast4() != null && !request.getUpiVpaOrCardLast4().isBlank()) {
            tx.setUpiVpaOrCardLast4(request.getUpiVpaOrCardLast4().trim());
        }

        BigDecimal capturedNow = attempt.getAmount();
        BigDecimal newAmountPaid = tx.getAmountPaid().add(capturedNow)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal newBalanceDue = tx.getTotalOrderAmount().subtract(newAmountPaid)
                .setScale(2, RoundingMode.HALF_UP);
        tx.setAmountPaid(newAmountPaid);
        tx.setBalanceDue(newBalanceDue);
        tx.setStatus(newBalanceDue.compareTo(BigDecimal.ZERO) <= 0
                ? PaymentStatus.CAPTURED : PaymentStatus.PARTIALLY_PAID);
        if (tx.getStatus() == PaymentStatus.CAPTURED) {
            tx.setPaidAt(now);
        }

        if (tx.getReceiptNumber() == null) {
            tx.setReceiptNumber("RCPT-" + now.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-"
                    + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        }

        tx.addInstallment(PaymentInstallment.builder()
                .installmentNumber(tx.getInstallments().size() + 1)
                .amount(capturedNow)
                .paymentMode(tx.getPaymentMode())
                .status(PaymentStatus.CAPTURED)
                .razorpayOrderId(orderId)
                .razorpayPaymentId(paymentId)
                .note("Razorpay checkout signature verified (HMAC-SHA256)")
                .paidAt(now)
                .build());

        PaymentTransaction saved = paymentRepository.save(tx);
        syncDiningPayment(saved);

        // FEATURE #253 - PAYMENT SUCCESS WHATSAPP
        sendPaymentSuccessWhatsAppSafely(saved.getId());

        return SignatureVerificationResponse.builder()
                .paymentId(saved.getId())
                .internalTransactionRef(saved.getInternalTransactionRef())
                .razorpayOrderId(orderId)
                .razorpayPaymentId(paymentId)
                .algorithm("HmacSHA256")
                .signatureValid(true)
                .updatedStatus(saved.getStatus())
                .receiptNumber(saved.getReceiptNumber())
                .verifiedAt(now)
                .securityMessage("Cryptographic HMAC-SHA256 signature verified. Payment of ₹" + capturedNow + " captured.")
                .build();
    }

    @Override
    @Transactional
    public SignatureVerificationResponse verifyWebhookSignature(String rawPayload, String webhookSignature) {
        if (webhookSignature == null || webhookSignature.isBlank()) {
            throw new SecurityException("Missing X-Razorpay-Signature header");
        }
        if (razorpayWebhookSecret == null || razorpayWebhookSecret.isBlank()) {
            throw new IllegalStateException("Razorpay webhook secret is not configured.");
        }

        String computed = computeHmacSha256Hex(rawPayload, razorpayWebhookSecret.trim());
        boolean valid = MessageDigest.isEqual(
                computed.getBytes(StandardCharsets.UTF_8),
                webhookSignature.trim().getBytes(StandardCharsets.UTF_8));

        if (!valid) {
            throw new SecurityException("Invalid Razorpay Webhook X-Razorpay-Signature");
        }

        JSONObject root = new JSONObject(rawPayload);
        String event = root.optString("event", "unknown");
        JSONObject paymentEntity = root.optJSONObject("payload") != null
                && root.getJSONObject("payload").optJSONObject("payment") != null
                        ? root.getJSONObject("payload").getJSONObject("payment").optJSONObject("entity")
                        : null;

        String orderId = paymentEntity != null ? paymentEntity.optString("order_id", null) : null;
        String paymentId = paymentEntity != null ? paymentEntity.optString("id", null) : null;

        PaymentAttempt attempt = (orderId != null)
                ? paymentAttemptRepository.findByRazorpayOrderId(orderId).orElse(null)
                : null;
        PaymentTransaction tx = attempt != null ? attempt.getPaymentTransaction() : null;
        if (tx != null) lockCallback(tx, attempt);

        LocalDateTime now = LocalDateTime.now();
        if (tx != null && attempt != null
                && "payment.captured".equalsIgnoreCase(event)
                && attempt.getStatus() != PaymentStatus.CAPTURED
                && tx.getStatus() != PaymentStatus.CAPTURED) {
            if (paymentId == null || !"INR".equals(paymentEntity.optString("currency"))
                    || !"captured".equals(paymentEntity.optString("status"))
                    || paymentEntity.optLong("amount", -1) != attempt.getAmount().movePointRight(2).longValueExact()) {
                throw new SecurityException("Captured payment amount or currency mismatch.");
            }
            requireCaptureFits(tx, attempt.getAmount());
            attempt.setRazorpayPaymentId(paymentId);
            attempt.setSignatureVerified(true);
            attempt.setStatus(PaymentStatus.CAPTURED);
            attempt.setCompletedAt(now);

            tx.setRazorpayOrderId(orderId);
            tx.setRazorpayPaymentId(paymentId);
            tx.setSignatureVerified(true);
            BigDecimal capturedNow = attempt.getAmount();
            BigDecimal paidNow = tx.getAmountPaid().add(capturedNow).setScale(2, RoundingMode.HALF_UP);
            BigDecimal balanceNow = tx.getTotalOrderAmount().subtract(paidNow).setScale(2, RoundingMode.HALF_UP);
            tx.setAmountPaid(paidNow);
            tx.setBalanceDue(balanceNow);
            tx.setStatus(balanceNow.compareTo(BigDecimal.ZERO) <= 0
                    ? PaymentStatus.CAPTURED : PaymentStatus.PARTIALLY_PAID);
            if (tx.getStatus() == PaymentStatus.CAPTURED) {
                tx.setPaidAt(now);
            }
            if (tx.getReceiptNumber() == null) {
                tx.setReceiptNumber("RCPT-" + now.format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-"
                        + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            }
            tx.addInstallment(PaymentInstallment.builder()
                    .installmentNumber(tx.getInstallments().size() + 1)
                    .amount(capturedNow).paymentMode(attempt.getPaymentMode()).status(PaymentStatus.CAPTURED)
                    .razorpayOrderId(orderId).razorpayPaymentId(paymentId)
                    .note("Verified Razorpay capture webhook").paidAt(now).build());
            PaymentTransaction saved = paymentRepository.save(tx);
            syncDiningPayment(saved);

            // FEATURE #253 - PAYMENT SUCCESS WHATSAPP (verified Razorpay webhook)
            sendPaymentSuccessWhatsAppSafely(saved.getId());
        }

        return SignatureVerificationResponse.builder()
                .paymentId(tx != null ? tx.getId() : null)
                .internalTransactionRef(tx != null ? tx.getInternalTransactionRef() : "WEBHOOK-EVENT")
                .razorpayOrderId(orderId)
                .razorpayPaymentId(paymentId)
                .algorithm("HmacSHA256-Webhook")
                .signatureValid(true)
                .updatedStatus(tx != null ? tx.getStatus() : null)
                .receiptNumber(tx != null ? tx.getReceiptNumber() : null)
                .verifiedAt(now)
                .securityMessage("Webhook event '" + event + "' verified via X-Razorpay-Signature.")
                .build();
    }

    // ==========================================
    // #138 PAYMENT RETRY
    // ==========================================
    @Override
    @Transactional
    public PaymentTransactionResponse retryFailedPayment(Long paymentId, PaymentRetryRequest request) {
        PaymentTransaction tx = findById(paymentId);

        if (tx.getOrderType() == PaymentOrderType.CHECKOUT_ORDER) {
            var checkout = lockCheckoutOrder(tx.getReferenceOrderId());
            entityManager.refresh(tx, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            validateCheckoutLedger(checkout, tx);
            return resumeCheckoutAdvance(checkout, tx);
        }

        if (tx.getOrderType() == PaymentOrderType.DINE_IN_TABLE) {
            var dining = lockDining(tx.getReferenceOrderId());
            entityManager.refresh(tx, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            validateDiningForPayment(dining);
            return resumeDining(tx, dining, request != null && request.getUpdatedPaymentMode() != null
                    ? request.getUpdatedPaymentMode() : tx.getPaymentMode());
        }
        // Retry is intentionally restricted to failed online transactions.
        if (tx.getStatus() != PaymentStatus.FAILED) {
            throw new IllegalArgumentException(
                    "Only FAILED payments can be retried. Current status: " + tx.getStatus());
        }

        if (tx.getBalanceDue() == null || tx.getBalanceDue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("There is no outstanding balance to retry.");
        }

        if (tx.getRetryCount() == null) {
            tx.setRetryCount(0);
        }
        if (tx.getRetryCount() >= 5) {
            throw new IllegalArgumentException(
                    "Maximum of 5 retry attempts reached for " + tx.getInternalTransactionRef());
        }

        PaymentMode selectedMode = request != null && request.getUpdatedPaymentMode() != null
                ? request.getUpdatedPaymentMode()
                : tx.getPaymentMode();

        if (!isRazorpayPaymentMode(selectedMode)) {
            throw new IllegalArgumentException(
                    "Retry supports only Razorpay UPI, CARD, NETBANKING, or WALLET payment modes.");
        }

        int nextRetryCount = tx.getRetryCount() + 1;
        int nextAttemptNumber = nextRetryCount + 1;
        String receiptRef = tx.getInternalTransactionRef() + "-R" + nextRetryCount;

        // Create the gateway order before changing the transaction state.
        String newRzpOrderId = createGatewayOrder(
                tx.getBalanceDue(), receiptRef, tx.getOrderType(), tx.getReferenceOrderId());

        LocalDateTime now = LocalDateTime.now();
        PaymentAttempt attempt = PaymentAttempt.builder()
                .attemptNumber(nextAttemptNumber)
                .razorpayOrderId(newRzpOrderId)
                .paymentMode(selectedMode)
                .amount(tx.getBalanceDue())
                .status(PaymentStatus.PENDING)
                .signatureVerified(false)
                .build();

        tx.addAttempt(attempt);
        tx.setRetryCount(nextRetryCount);
        tx.setLastRetryAt(now);
        tx.setPaymentMode(selectedMode);
        // Keep the latest order ID for compatibility with existing frontend DTOs.
        // Previous order IDs remain available in payment_attempts.
        tx.setRazorpayOrderId(newRzpOrderId);
        tx.setRazorpayPaymentId(null);
        tx.setRazorpaySignature(null);
        tx.setSignatureVerified(false);
        tx.setStatus(PaymentStatus.PENDING);
        tx.setFailureCode(null);
        tx.setFailureReason(null);

        PaymentTransaction saved = paymentRepository.save(tx);
        String msg = String.format(
                "Retry attempt #%d initialized with Razorpay order %s for ₹%.2f.",
                saved.getRetryCount(), newRzpOrderId, saved.getBalanceDue());

        return mapToResponse(saved, msg);
    }

    private boolean isRazorpayPaymentMode(PaymentMode mode) {
        return mode == PaymentMode.RAZORPAY_UPI
                || mode == PaymentMode.RAZORPAY_CARD
                || mode == PaymentMode.RAZORPAY_NETBANKING
                || mode == PaymentMode.RAZORPAY_WALLET;
    }

    // ==========================================
    // #139 REFUND (FULL OR PARTIAL)
    // ==========================================
    @Override
    @Transactional
    public PaymentTransactionResponse processRefund(Long paymentId, RefundPaymentRequest request) {
        PaymentTransaction tx = findById(paymentId);
        com.godavariskitchen.security.CustomerScope.requireStaff();
        // Never mark a checkout refund processed using the legacy refund path.
        // Checkout cancellation/refund reconciliation must be connected separately.
        if (tx.getOrderType() == PaymentOrderType.CHECKOUT_ORDER) {
            throw new IllegalStateException(
                    "Checkout refunds require staff reconciliation through the checkout cancellation workflow.");
        }
        if (tx.getOrderType() == PaymentOrderType.DINE_IN_TABLE) {
            lockDining(tx.getReferenceOrderId());
        }
        entityManager.refresh(tx, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);

        if (tx.getAmountPaid() == null || tx.getAmountPaid().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("No captured funds available to refund for " + tx.getInternalTransactionRef());
        }

        BigDecimal refundableRemaining = tx.getAmountPaid().subtract(tx.getTotalRefundedAmount()).setScale(2, RoundingMode.HALF_UP);
        if (refundableRemaining.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Entire paid amount ₹" + tx.getAmountPaid() + " has already been refunded");
        }

        BigDecimal refundAmt = (request.getRefundAmount() != null)
                ? request.getRefundAmount().setScale(2, RoundingMode.HALF_UP)
                : refundableRemaining;

        if (refundAmt.signum() <= 0 || refundAmt.compareTo(refundableRemaining) > 0) {
            throw new IllegalArgumentException(String.format(
                    "Requested refund ₹%.2f exceeds remaining refundable balance ₹%.2f", refundAmt, refundableRemaining));
        }

        if (tx.getOrderType() == PaymentOrderType.DINE_IN_TABLE) {
            var dining = lockDining(tx.getReferenceOrderId());
            if (tx.getAttempts().stream().filter(a -> a.getStatus() == PaymentStatus.CAPTURED).count() != 1
                    || tx.getInstallments().stream().anyMatch(i -> i.getPaymentMode() == PaymentMode.CASH)
                    || tx.getRazorpayPaymentId() == null
                    || refundAmt.compareTo(tx.getAmountPaid().subtract(tx.getTotalRefundedAmount())) > 0) {
                throw new IllegalStateException("Split or offline refunds require manual reconciliation.");
            }
            if (dining.getStatus() != com.godavariskitchen.enums.DineInOrderStatus.CANCELLED) {
                throw new IllegalStateException("Cancel the food booking through staff before refunding it.");
            }
        }
        String rzpRefundId = executeGatewayRefund(tx.getRazorpayPaymentId(), refundAmt, request.getReason());
        String actor = (request.getInitiatedBy() != null && !request.getInitiatedBy().isBlank())
                ? request.getInitiatedBy().trim().toUpperCase()
                : "ADMIN";

        LocalDateTime now = LocalDateTime.now();
        tx.addRefund(PaymentRefundRecord.builder()
                .razorpayRefundId(rzpRefundId)
                .refundAmount(refundAmt)
                .status(RefundStatus.PROCESSED)
                .reason(request.getReason().trim())
                .initiatedBy(actor)
                .processedAt(now)
                .build());

        BigDecimal totalRefundedNow = tx.getTotalRefundedAmount().add(refundAmt).setScale(2, RoundingMode.HALF_UP);
        tx.setTotalRefundedAmount(totalRefundedNow);

        if (totalRefundedNow.compareTo(tx.getAmountPaid()) >= 0) {
            tx.setStatus(PaymentStatus.REFUNDED);
        } else {
            tx.setStatus(PaymentStatus.PARTIALLY_REFUNDED);
        }

        PaymentTransaction saved = paymentRepository.save(tx);
        if (saved.getOrderType() == PaymentOrderType.DINE_IN_TABLE) {
            var dining = lockDining(saved.getReferenceOrderId());
            dining.setPaymentStatus(saved.getStatus());
        }
        String msg = String.format("Refund of ₹%.2f processed (%s). Total refunded: ₹%.2f / ₹%.2f.",
                refundAmt, rzpRefundId, totalRefundedNow, saved.getAmountPaid());

        return mapToResponse(saved, msg);
    }

    // ==========================================
    // #140 PAYMENT HISTORY
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> getCustomerPaymentHistory(Long customerId, PaymentStatus status) {
        com.godavariskitchen.security.CustomerScope.requireOwner(customerId);
        List<PaymentTransaction> list = (status != null)
                ? paymentRepository.findByCustomerIdAndStatusOrderByCreatedAtDesc(customerId, status)
                : paymentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);

        return list.stream()
                .map(tx -> mapToResponse(tx, "Status: " + tx.getStatus() + " | Paid: ₹" + tx.getAmountPaid()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> getOrderPayments(PaymentOrderType orderType, Long referenceOrderId) {
        return paymentRepository.findByOrderTypeAndReferenceOrderIdOrderByCreatedAtDesc(orderType, referenceOrderId)
                .stream()
                .filter(tx -> {
                    try { com.godavariskitchen.security.CustomerScope.requireOwner(tx.getCustomerId()); return true; }
                    catch (org.springframework.security.access.AccessDeniedException e) { return false; }
                })
                .map(tx -> mapToResponse(tx, "Order " + orderType + " #" + referenceOrderId + " — " + tx.getStatus()))
                .collect(Collectors.toList());
    }

    // ==========================================
    // #141 PAYMENT STATUS
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public PaymentStatusResponse getPaymentStatus(Long paymentId) {
        PaymentTransaction tx = findById(paymentId);

        String summary = switch (tx.getStatus()) {
            case CAPTURED -> String.format("Payment of ₹%.2f captured on %s (Receipt: %s).",
                    tx.getAmountPaid(),
                    tx.getPaidAt() != null ? tx.getPaidAt().format(INDIAN_12HR_FORMATTER) : "N/A",
                    tx.getReceiptNumber());
            case PARTIALLY_PAID -> String.format("Partially paid ₹%.2f of ₹%.2f. Remaining balance due: ₹%.2f.",
                    tx.getAmountPaid(), tx.getTotalOrderAmount(), tx.getBalanceDue());
            case FAILED -> String.format("Payment failed [%s]: %s (Retries used: %d/5).",
                    tx.getFailureCode(), tx.getFailureReason(), tx.getRetryCount());
            case REFUNDED, PARTIALLY_REFUNDED -> String.format("Refunded ₹%.2f out of ₹%.2f paid.",
                    tx.getTotalRefundedAmount(), tx.getAmountPaid());
            default -> String.format("Awaiting payment completion of ₹%.2f (Status: %s).",
                    tx.getBalanceDue(), tx.getStatus());
        };

        return PaymentStatusResponse.builder()
                .paymentId(tx.getId())
                .internalTransactionRef(tx.getInternalTransactionRef())
                .invoiceNumber(tx.getInvoiceNumber())
                .receiptNumber(tx.getReceiptNumber())
                .orderType(tx.getOrderType())
                .referenceOrderId(tx.getReferenceOrderId())
                .paymentMode(tx.getPaymentMode())
                .status(tx.getStatus())
                .totalOrderAmount(tx.getTotalOrderAmount())
                .amountPaid(tx.getAmountPaid())
                .balanceDue(tx.getBalanceDue())
                .checkoutAmount(activeCheckoutAmount(tx))
                .totalRefundedAmount(tx.getTotalRefundedAmount())
                .signatureVerified(tx.getSignatureVerified())
                .retryCount(tx.getRetryCount())
                .failureCode(tx.getFailureCode())
                .failureReason(tx.getFailureReason())
                .paidAt(tx.getPaidAt())
                .statusSummary(summary)
                .build();
    }

    // ==========================================
    // #142 FAILED PAYMENT HANDLING
    // ==========================================
    @Override
    @Transactional
    public PaymentTransactionResponse recordFailedPayment(Long paymentId, RecordFailedPaymentRequest request) {
        PaymentTransaction tx = findById(paymentId);

        if (tx.getOrderType() == PaymentOrderType.CHECKOUT_ORDER) {
            var checkout = lockCheckoutOrder(tx.getReferenceOrderId());
            entityManager.refresh(tx, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            validateCheckoutLedger(checkout, tx);
            // A dismissed checkout or browser failure is not proof of payment failure.
            // Do not create a second gateway order or erase an already captured advance.
            return mapToResponse(tx, "Refresh payment status or retry the same checkout.");
        }

        if (tx.getStatus() == PaymentStatus.CAPTURED) {
            throw new IllegalArgumentException("Cannot mark an already CAPTURED payment as FAILED");
        }

        if (tx.getOrderType() == PaymentOrderType.DINE_IN_TABLE) {
            var dining = lockDining(tx.getReferenceOrderId());
            entityManager.refresh(tx, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            // Client failure is not proof of gateway failure; keep the same checkout order for retry.
            return mapToResponse(tx, "Continue or retry the existing verified checkout.");
        }
        tx.setStatus(PaymentStatus.FAILED);
        tx.setFailureCode(request.getFailureCode().trim().toUpperCase());
        tx.setFailureReason(request.getFailureReason().trim());

        PaymentAttempt latestAttempt = tx.getAttempts() == null || tx.getAttempts().isEmpty()
                ? null
                : tx.getAttempts().get(tx.getAttempts().size() - 1);
        if (latestAttempt != null && latestAttempt.getStatus() != PaymentStatus.CAPTURED) {
            latestAttempt.setStatus(PaymentStatus.FAILED);
            latestAttempt.setFailureCode(tx.getFailureCode());
            latestAttempt.setFailureReason(tx.getFailureReason());
            latestAttempt.setCompletedAt(LocalDateTime.now());
        }
        if (request.getRazorpayPaymentId() != null && !request.getRazorpayPaymentId().isBlank()) {
            tx.setRazorpayPaymentId(request.getRazorpayPaymentId().trim());
        }
        tx.setSignatureVerified(false);

        PaymentTransaction saved = paymentRepository.save(tx);
        String msg = String.format("Payment marked FAILED [%s]: %s. Eligible for retry (%d/5 attempts used).",
                saved.getFailureCode(), saved.getFailureReason(), saved.getRetryCount());

        return mapToResponse(saved, msg);
    }

    // ==========================================
    // #143 TRANSACTION DETAILS
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public PaymentTransactionResponse getTransactionDetails(Long paymentId) {
        PaymentTransaction tx = findById(paymentId);
        return mapToResponse(tx, "Full transaction audit retrieved for " + tx.getInternalTransactionRef());
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentTransactionResponse getTransactionByRef(String transactionRef) {
        PaymentTransaction tx = paymentRepository.findByInternalTransactionRef(transactionRef.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found with reference: " + transactionRef));
        com.godavariskitchen.security.CustomerScope.requireOwner(tx.getCustomerId());
        return mapToResponse(tx, "Full transaction audit retrieved for " + tx.getInternalTransactionRef());
    }

    // ==========================================
    // #144 PDF INVOICE & #147 RECEIPT DOWNLOAD
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public byte[] generateTaxInvoicePdf(Long paymentId) {
        PaymentTransaction tx = findById(paymentId);
        return pdfGeneratorService.buildTaxInvoicePdf(tx);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generatePaymentReceiptPdf(Long paymentId) {
        PaymentTransaction tx = findById(paymentId);
        return pdfGeneratorService.buildPaymentReceiptPdf(tx);
    }

    // ==========================================
    // #145 EMAIL INVOICE
    // ==========================================
    @Override
    @Transactional
    public PaymentNotificationResponse sendEmailInvoice(Long paymentId) {
        PaymentTransaction tx = findById(paymentId);
        byte[] invoicePdf = pdfGeneratorService.buildTaxInvoicePdf(tx);
        LocalDateTime now = LocalDateTime.now();
        String deliveryMode;
        boolean delivered = false;

        if (emailEnabled) {
            try {
                MimeMessage mimeMessage = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
                helper.setFrom(senderEmail);
                helper.setTo(tx.getCustomerEmail());
                helper.setSubject(merchantName + " — GST Tax Invoice " + tx.getInvoiceNumber());
                helper.setText(String.format(
                        "Namaste %s,\n\nThank you for ordering from %s!\n"
                                + "Please find attached your GST Tax Invoice (%s) for Order #%d.\n"
                                + "Total Amount: ₹%.2f | Amount Paid: ₹%.2f | Status: %s\n"
                                + "Timestamp: %s\n\nWarm regards,\n%s Team",
                        tx.getCustomerName(), merchantName, tx.getInvoiceNumber(),
                        tx.getReferenceOrderId(), tx.getTotalOrderAmount(), tx.getAmountPaid(),
                        tx.getStatus(), now.format(INDIAN_12HR_FORMATTER), merchantName));
                helper.addAttachment(tx.getInvoiceNumber() + ".pdf", new ByteArrayResource(invoicePdf));
                mailSender.send(mimeMessage);
                deliveryMode = "LIVE_SMTP_ACCEPTED";
                delivered = true;
            } catch (Exception ex) {
                log.warn("SMTP dispatch failed for invoice {}: {}", tx.getInvoiceNumber(), ex.getMessage());
                deliveryMode = "SMTP_FAILED";
            }
        } else {
            deliveryMode = "SMTP_DISABLED";
        }

        if (delivered) {
            tx.setEmailInvoiceSent(true);
            tx.setEmailInvoiceSentAt(now);
            paymentRepository.save(tx);
        }

        return PaymentNotificationResponse.builder()
                .paymentId(tx.getId())
                .invoiceNumber(tx.getInvoiceNumber())
                .receiptNumber(tx.getReceiptNumber())
                .channel("EMAIL")
                .recipient(tx.getCustomerEmail())
                .deliveryMode(deliveryMode)
                .externalMessageId(null)
                .delivered(delivered)
                .messagePreview(delivered
                        ? "SMTP accepted the invoice email with PDF attachment."
                        : "Invoice email was not sent. Check SMTP configuration and backend logs.")
                .sentAt(delivered ? now : null)
                .build();
    }

    // ==========================================
    // #146 WHATSAPP CONFIRMATION
    // ==========================================
    @Override
    @Transactional
    public PaymentNotificationResponse sendWhatsAppConfirmation(Long paymentId, WhatsAppReceiptRequest request) {
        PaymentTransaction tx = findById(paymentId);

        // Never send a payment-success message for an unverified or unsuccessful payment.
        if (tx.getStatus() != PaymentStatus.CAPTURED
                || !Boolean.TRUE.equals(tx.getSignatureVerified())) {
            throw new IllegalStateException(
                    "WhatsApp payment confirmation is allowed only after payment capture is verified.");
        }

        String targetPhone = (request != null
                && request.getOverridePhoneNumber() != null
                && !request.getOverridePhoneNumber().isBlank())
                        ? request.getOverridePhoneNumber().trim()
                        : tx.getCustomerPhone();

        if (targetPhone == null || targetPhone.isBlank()) {
            throw new IllegalArgumentException("Customer WhatsApp phone number is missing.");
        }

        LocalDateTime now = LocalDateTime.now();
        String previewText = String.format(
                "Namaste %s! Payment of ₹%.2f received at %s for %s #%d. Invoice: %s | Status: %s (%s).",
                tx.getCustomerName(), tx.getAmountPaid(), merchantName,
                tx.getOrderType(), tx.getReferenceOrderId(), tx.getInvoiceNumber(),
                tx.getStatus(), now.format(INDIAN_12HR_FORMATTER));

        // Idempotency: do not send a second confirmation once Meta has accepted one.
        if (Boolean.TRUE.equals(tx.getWhatsappConfirmationSent())) {
            return PaymentNotificationResponse.builder()
                    .paymentId(tx.getId())
                    .invoiceNumber(tx.getInvoiceNumber())
                    .receiptNumber(tx.getReceiptNumber())
                    .channel("WHATSAPP")
                    .recipient(targetPhone)
                    .deliveryMode("ALREADY_SENT")
                    .externalMessageId(tx.getWhatsappMessageId())
                    .delivered(true)
                    .messagePreview(previewText)
                    .sentAt(tx.getWhatsappConfirmationSentAt())
                    .build();
        }

        String wamid = null;
        String deliveryMode = "SANDBOX_LOGGED";
        boolean delivered = false;

        if (whatsappEnabled) {
            try {
                RestTemplate restTemplate = new RestTemplate();
                String endpoint = whatsappApiUrl + "/" + whatsappPhoneNumberId + "/messages";

                HttpHeaders headers = new HttpHeaders();
                headers.setBearerAuth(whatsappAccessToken);
                headers.setContentType(MediaType.APPLICATION_JSON);

                Map<String, Object> body = new HashMap<>();
                body.put("messaging_product", "whatsapp");
                body.put("to", targetPhone.replace("+", "").replaceAll("\\s+", ""));
                body.put("type", "text");
                body.put("text", Map.of("body", previewText));

                ResponseEntity<String> resp = restTemplate.postForEntity(
                        endpoint, new HttpEntity<>(body, headers), String.class);

                if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                    JSONObject json = new JSONObject(resp.getBody());
                    if (json.has("messages")
                            && json.getJSONArray("messages").length() > 0) {
                        String returnedMessageId = json.getJSONArray("messages")
                                .getJSONObject(0).optString("id", null);

                        if (returnedMessageId != null && !returnedMessageId.isBlank()) {
                            wamid = returnedMessageId;
                            deliveryMode = "LIVE_WHATSAPP_CLOUD";
                            delivered = true;
                        } else {
                            deliveryMode = "API_ACCEPTED_WITHOUT_MESSAGE_ID";
                        }
                    } else {
                        deliveryMode = "API_RESPONSE_WITHOUT_MESSAGE_ID";
                    }
                } else {
                    deliveryMode = "WHATSAPP_API_REJECTED";
                }
            } catch (Exception ex) {
                log.warn("WhatsApp Cloud API dispatch failed for payment {}: {}",
                        paymentId, ex.getMessage());
                deliveryMode = "SANDBOX_FALLBACK";
            }
        }

        // Mark sent only when the WhatsApp Cloud API accepted the message and returned a message ID.
        if (delivered) {
            tx.setWhatsappConfirmationSent(true);
            tx.setWhatsappConfirmationSentAt(now);
            tx.setWhatsappMessageId(wamid);
            paymentRepository.save(tx);
        }

        return PaymentNotificationResponse.builder()
                .paymentId(tx.getId())
                .invoiceNumber(tx.getInvoiceNumber())
                .receiptNumber(tx.getReceiptNumber())
                .channel("WHATSAPP")
                .recipient(targetPhone)
                .deliveryMode(deliveryMode)
                .externalMessageId(wamid)
                .delivered(delivered)
                .messagePreview(previewText)
                .sentAt(delivered ? now : null)
                .build();
    }

    /**
     * Best-effort automatic notification after a trusted payment verification.
     * A WhatsApp failure must not undo a successfully captured payment.
     */
    private void sendPaymentSuccessWhatsAppSafely(Long paymentId) {
        try {
            sendWhatsAppConfirmation(paymentId, null);
        } catch (Exception ex) {
            log.error("Payment success WhatsApp notification failed for payment ID: {}",
                    paymentId, ex);
        }
    }

    // ==========================================
    // RAZORPAY SDK & CRYPTOGRAPHIC HELPERS
    // ==========================================
    /**
     * Returns true only when a real Razorpay Test or Live key pair is configured.
     * Test Mode credentials are real gateway credentials; they must not be replaced
     * with locally generated/simulated Razorpay order IDs.
     */
    private boolean isRazorpayConfigured() {
        if (razorpayKeyId == null || razorpayKeySecret == null) {
            return false;
        }

        String keyId = razorpayKeyId.trim();
        String keySecret = razorpayKeySecret.trim();

        return !keyId.isEmpty()
                && !keySecret.isEmpty()
                && (keyId.startsWith("rzp_test_") || keyId.startsWith("rzp_live_"));
    }

    private String getGatewayMode() {
        if (!isRazorpayConfigured()) {
            return "NOT_CONFIGURED";
        }

        return razorpayKeyId.trim().startsWith("rzp_test_")
                ? "TEST_RAZORPAY"
                : "LIVE_RAZORPAY";
    }

    private String createGatewayOrder(
            BigDecimal amountInr,
            String receiptRef,
            PaymentOrderType orderType,
            Long refOrderId) {

        if (!isRazorpayConfigured()) {
            throw new IllegalStateException(
                    "Razorpay credentials are missing or invalid. Configure "
                    + "RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET before initiating an online payment.");
        }

        if (amountInr == null || amountInr.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Razorpay order amount must be greater than zero.");
        }

        long amountInPaise = amountInr
                .multiply(new BigDecimal("100"))
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact();

        try {
            RazorpayClient client = new RazorpayClient(
                    razorpayKeyId.trim(), razorpayKeySecret.trim());

            JSONObject options = new JSONObject();
            options.put("amount", amountInPaise);
            options.put("currency", "INR");
            options.put("receipt", receiptRef);

            JSONObject notes = new JSONObject();
            notes.put("merchant", merchantName);
            notes.put("order_type", orderType.name());
            notes.put("reference_order_id", String.valueOf(refOrderId));
            options.put("notes", notes);

            Order order = client.orders.create(options);
            String orderId = order.get("id");

            if (orderId == null || orderId.isBlank()) {
                throw new IllegalStateException("Razorpay returned an empty order ID.");
            }

            log.info("Razorpay order created successfully. Gateway mode: {}, receipt: {}",
                    getGatewayMode(), receiptRef);
            return orderId;

        } catch (Exception e) {
            log.error("Razorpay order creation failed. Gateway mode: {}, receipt: {}",
                    getGatewayMode(), receiptRef, e);
            throw new RuntimeException(
                    "Razorpay order creation failed: " + e.getMessage(), e);
        }
    }

    private String executeGatewayRefund(
            String razorpayPaymentId,
            BigDecimal refundAmountInr,
            String reason) {

        if (!isRazorpayConfigured()) {
            throw new IllegalStateException(
                    "Razorpay credentials are missing. A real refund cannot be processed.");
        }

        if (razorpayPaymentId == null || !razorpayPaymentId.startsWith("pay_")) {
            throw new IllegalArgumentException(
                    "A valid Razorpay payment ID is required to process a refund.");
        }

        long refundPaise = refundAmountInr
                .multiply(new BigDecimal("100"))
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact();

        try {
            RazorpayClient client = new RazorpayClient(
                    razorpayKeyId.trim(), razorpayKeySecret.trim());

            JSONObject refundRequest = new JSONObject();
            refundRequest.put("amount", refundPaise);
            refundRequest.put("speed", "normal");

            JSONObject notes = new JSONObject();
            notes.put("reason", reason != null ? reason : "Customer refund");
            refundRequest.put("notes", notes);

            Refund refund = client.payments.refund(razorpayPaymentId, refundRequest);
            return refund.get("id");

        } catch (Exception e) {
            log.error("Razorpay refund failed for payment ID {}", razorpayPaymentId, e);
            throw new RuntimeException("Razorpay refund failed: " + e.getMessage(), e);
        }
    }

    private boolean verifyHmacSha256(String orderId, String paymentId, String providedSignature) {
        if (!isRazorpayConfigured()) {
            throw new IllegalStateException(
                    "Razorpay credentials are not configured; payment signatures cannot be verified.");
        }
        if (orderId == null || paymentId == null || providedSignature == null
                || providedSignature.isBlank()) {
            throw new IllegalArgumentException("Razorpay order ID, payment ID, and signature are required.");
        }
        String payload = orderId + "|" + paymentId;
        String expectedSignature = computeHmacSha256Hex(payload, razorpayKeySecret);
        return MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                providedSignature.getBytes(StandardCharsets.UTF_8));
    }

    private String computeHmacSha256Hex(String data, String secret) {
        try {
            Mac sha256Hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            sha256Hmac.init(secretKey);
            byte[] hashBytes = sha256Hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(2 * hashBytes.length);
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("Error computing HMAC-SHA256 signature", e);
        }
    }


    // ==========================================
    // FLOW 2: VERIFIED 50% CART CHECKOUT ADVANCE
    // ==========================================

    private com.godavariskitchen.entity.Order lockCheckoutOrder(Long id) {
        var order = entityManager.find(com.godavariskitchen.entity.Order.class, id,
                jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if (order == null) {
            throw new ResourceNotFoundException("Checkout order not found.");
        }
        if (order.getPaymentMethod()
                != com.godavariskitchen.enums.PaymentMethod.RAZORPAY_ADVANCE_COD) {
            throw new IllegalStateException(
                    "This checkout order is not configured for an online advance.");
        }
        return order;
    }

    private BigDecimal checkoutTaxableAmount(com.godavariskitchen.entity.Order order) {
        BigDecimal taxable = order.getSubtotal().subtract(order.getDiscountAmount())
                .max(BigDecimal.ZERO).setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal expectedTotal = taxable.add(order.getCgst()).add(order.getSgst())
                .add(order.getDeliveryCharge());
        if (expectedTotal.compareTo(order.getTotalAmount()) != 0) {
            throw new IllegalStateException("Checkout billing amounts require reconciliation.");
        }
        return taxable;
    }

    private void validateCheckoutLedger(com.godavariskitchen.entity.Order order,
            PaymentTransaction tx) {
        if (tx.getOrderType() != PaymentOrderType.CHECKOUT_ORDER
                || !java.util.Objects.equals(tx.getReferenceOrderId(), order.getId())
                || !java.util.Objects.equals(tx.getCustomerId(), order.getCustomerId())
                || tx.getTotalOrderAmount() == null
                || tx.getTotalOrderAmount().compareTo(order.getTotalAmount()) != 0
                || tx.getTaxableAmount() == null
                || tx.getTaxableAmount().compareTo(checkoutTaxableAmount(order)) != 0
                || tx.getCgstAmount() == null || tx.getCgstAmount().compareTo(order.getCgst()) != 0
                || tx.getSgstAmount() == null || tx.getSgstAmount().compareTo(order.getSgst()) != 0
                || !"INR".equals(tx.getCurrency())
                || tx.getAmountPaid() == null || tx.getAmountPaid().signum() < 0
                || tx.getBalanceDue() == null || tx.getBalanceDue().signum() < 0
                || tx.getTotalRefundedAmount() == null || tx.getTotalRefundedAmount().signum() < 0
                || tx.getAmountPaid().add(tx.getBalanceDue()).compareTo(tx.getTotalOrderAmount()) != 0) {
            throw new IllegalStateException("Checkout payment ledger requires staff reconciliation.");
        }
    }

    private PaymentTransactionResponse initiateCheckoutAdvance(CreatePaymentOrderRequest request) {
        var order = lockCheckoutOrder(request.getReferenceOrderId());
        com.godavariskitchen.security.CustomerScope.requireOwner(order.getCustomerId());

        if (!java.util.Objects.equals(request.getCustomerId(), order.getCustomerId())
                || order.getUser() == null
                || !java.util.Objects.equals(order.getUser().getId(), order.getCustomerId())) {
            throw new IllegalArgumentException("Payment must belong to the checkout customer.");
        }
        if (!isRazorpayPaymentMode(request.getPaymentMode())) {
            throw new IllegalArgumentException("Choose a verified Razorpay payment method for the advance.");
        }

        // Row lock on the checkout order serializes initiation and callback processing.
        var existing = paymentRepository.findByOrderTypeAndReferenceOrderIdOrderByCreatedAtDesc(
                PaymentOrderType.CHECKOUT_ORDER, order.getId());

        if (existing.size() > 1) {
            throw new IllegalStateException("Multiple checkout payments require staff reconciliation.");
        }
        if (!existing.isEmpty()) {
            PaymentTransaction tx = existing.get(0);
            entityManager.refresh(tx, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            validateCheckoutLedger(order, tx);
            return resumeCheckoutAdvance(order, tx);
        }
        if (order.getStatus() != OrderStatus.PLACED) {
            throw new IllegalStateException("Only a newly placed checkout order can start advance payment.");
        }

        // Never calculate the charge from client-provided amount or customer details.
        BigDecimal total = order.getTotalAmount().setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal taxable = checkoutTaxableAmount(order);
        BigDecimal advance = CheckoutAdvancePolicy.requiredAdvance(total);
        BigDecimal remaining = CheckoutAdvancePolicy.remainingBalance(total);
        if (remaining.signum() <= 0) {
            throw new IllegalStateException("Checkout total is too small for split payment.");
        }

        var user = order.getUser();
        String name = (java.util.Objects.toString(user.getFirstName(), "") + " "
                + java.util.Objects.toString(user.getLastName(), "")).trim();
        String email = java.util.Objects.toString(user.getEmail(), "").trim();
        String phone = java.util.Objects.toString(order.getContactPhone(), "").trim();
        if (name.isBlank() || email.isBlank() || phone.isBlank()) {
            throw new IllegalStateException("Complete the checkout customer and contact details first.");
        }

        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String uid = UUID.randomUUID().toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
        String internalRef = "GK-TXN-" + date + "-" + uid;

        String gatewayOrder = createGatewayOrder(
                advance, internalRef, PaymentOrderType.CHECKOUT_ORDER, order.getId());

        PaymentTransaction tx = PaymentTransaction.builder()
                .internalTransactionRef(internalRef)
                .invoiceNumber("INV-GK-" + date + "-" + uid)
                .customerId(order.getCustomerId())
                .customerName(name)
                .customerEmail(email)
                .customerPhone(phone)
                .orderType(PaymentOrderType.CHECKOUT_ORDER)
                .referenceOrderId(order.getId())
                .paymentMode(request.getPaymentMode())
                .status(PaymentStatus.CREATED)
                .currency("INR")
                .taxableAmount(taxable)
                .cgstAmount(order.getCgst())
                .sgstAmount(order.getSgst())
                .totalOrderAmount(total)
                .amountPaid(BigDecimal.ZERO.setScale(2))
                .balanceDue(total)
                .totalRefundedAmount(BigDecimal.ZERO.setScale(2))
                .partialPaymentAllowed(true)
                .razorpayOrderId(gatewayOrder)
                .signatureVerified(false)
                .gatewayMode(getGatewayMode())
                .retryCount(0)
                .emailInvoiceSent(false)
                .whatsappConfirmationSent(false)
                .build();

        tx.addAttempt(PaymentAttempt.builder()
                .attemptNumber(1)
                .razorpayOrderId(gatewayOrder)
                .paymentMode(request.getPaymentMode())
                .amount(advance)
                .status(PaymentStatus.CREATED)
                .signatureVerified(false)
                .build());

        return mapToResponse(paymentRepository.save(tx),
                "Pay 50% advance through Razorpay. The remaining balance is due on delivery.");
    }

    private PaymentTransactionResponse resumeCheckoutAdvance(
            com.godavariskitchen.entity.Order order, PaymentTransaction tx) {

        if (order.getStatus() == OrderStatus.CANCELLED
                || tx.getStatus() == PaymentStatus.REFUNDED
                || tx.getStatus() == PaymentStatus.PARTIALLY_REFUNDED
                || tx.getStatus() == PaymentStatus.REFUND_INITIATED
                || tx.getStatus() == PaymentStatus.CANCELLED
                || tx.getTotalRefundedAmount().signum() > 0) {
            throw new IllegalStateException("Contact restaurant staff about this checkout payment.");
        }

        BigDecimal required = CheckoutAdvancePolicy.requiredAdvance(order.getTotalAmount());
        if (verifiedCheckoutAdvance(tx, required)) {
            return mapToResponse(tx, tx.getBalanceDue().signum() == 0
                    ? "Checkout bill is fully paid."
                    : "Advance verified. Remaining balance is due on delivery.");
        }

        if (order.getStatus() != OrderStatus.PLACED
                || tx.getAmountPaid().signum() != 0
                || tx.getAttempts().size() != 1
                || activeCheckoutAmount(tx) == null
                || activeCheckoutAmount(tx).compareTo(required) != 0) {
            throw new IllegalStateException("Checkout requires payment reconciliation.");
        }

        // Keep the same gateway order for retries; no multiple live advance attempts.
        return mapToResponse(tx, "Complete or retry the existing 50% advance checkout.");
    }

    private boolean verifiedCheckoutAdvance(PaymentTransaction tx, BigDecimal required) {
        return Boolean.TRUE.equals(tx.getSignatureVerified())
                && tx.getTotalRefundedAmount().signum() == 0
                && (tx.getStatus() == PaymentStatus.PARTIALLY_PAID
                        || tx.getStatus() == PaymentStatus.CAPTURED)
                && tx.getAmountPaid().compareTo(required) >= 0
                && tx.getAttempts().size() == 1
                && tx.getAttempts().stream().anyMatch(attempt ->
                        attempt.getStatus() == PaymentStatus.CAPTURED
                                && Boolean.TRUE.equals(attempt.getSignatureVerified())
                                && attempt.getRazorpayPaymentId() != null
                                && attempt.getRazorpayOrderId() != null
                                && attempt.getAmount().compareTo(required) == 0);
    }

    // Staff-only COD settlement. This does not mark an order delivered.
    // Delivery assignment/OTP authorization will be integrated in Flow 2 separately.
    private PaymentTransactionResponse recordCheckoutCashBalance(
            PaymentTransaction tx, PartialPaymentRequest request) {

        com.godavariskitchen.security.CustomerScope.requireStaff();
        var order = lockCheckoutOrder(tx.getReferenceOrderId());
        entityManager.refresh(tx, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        validateCheckoutLedger(order, tx);

        BigDecimal required = CheckoutAdvancePolicy.requiredAdvance(order.getTotalAmount());
        if (!verifiedCheckoutAdvance(tx, required)) {
            throw new IllegalStateException("Verified online advance is required before cash collection.");
        }
        if (tx.getStatus() == PaymentStatus.CAPTURED && tx.getBalanceDue().signum() == 0) {
            return mapToResponse(tx, "Checkout balance has already been collected.");
        }
        if (order.getStatus() != OrderStatus.OUT_FOR_DELIVERY) {
            throw new IllegalStateException("Cash collection is allowed only at delivery handover.");
        }
        if (request.getPaymentMode() != PaymentMode.CASH
                && request.getPaymentMode() != PaymentMode.CASH_ON_DELIVERY) {
            throw new IllegalArgumentException("Record only cash actually received at delivery.");
        }
        if (request.getRazorpayPaymentId() != null || request.getRazorpaySignature() != null) {
            throw new IllegalArgumentException("Do not supply gateway identifiers for a cash payment.");
        }

        BigDecimal remaining = CheckoutAdvancePolicy.remainingBalance(order.getTotalAmount());
        BigDecimal cash = request.getInstallmentAmount().setScale(2, RoundingMode.UNNECESSARY);
        if (tx.getStatus() != PaymentStatus.PARTIALLY_PAID
                || tx.getAmountPaid().compareTo(required) != 0
                || tx.getBalanceDue().compareTo(remaining) != 0
                || cash.compareTo(remaining) != 0) {
            throw new IllegalArgumentException("Cash amount must exactly match the verified outstanding balance.");
        }

        LocalDateTime now = LocalDateTime.now();
        var auth = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();

        tx.addInstallment(PaymentInstallment.builder()
                .installmentNumber(tx.getInstallments().size() + 1)
                .amount(cash)
                .paymentMode(PaymentMode.CASH_ON_DELIVERY)
                .status(PaymentStatus.CAPTURED)
                .note("Cash balance recorded by authorized restaurant staff: " + auth.getName())
                .paidAt(now)
                .build());
        tx.setAmountPaid(tx.getTotalOrderAmount());
        tx.setBalanceDue(BigDecimal.ZERO.setScale(2));
        tx.setStatus(PaymentStatus.CAPTURED);
        tx.setPaidAt(now);

        return mapToResponse(paymentRepository.save(tx),
                "Cash balance recorded. Checkout bill is fully paid.");
    }

    private com.godavariskitchen.entity.DineInOrder lockDining(Long id) {
        var order = entityManager.find(com.godavariskitchen.entity.DineInOrder.class, id,
                jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if (order == null) throw new ResourceNotFoundException("Dine-in order not found.");
        return order;
    }

    private void lockCallback(PaymentTransaction tx, PaymentAttempt attempt) {
        if (tx.getOrderType() == PaymentOrderType.DINE_IN_TABLE) lockDining(tx.getReferenceOrderId());
        if (tx.getOrderType() == PaymentOrderType.CHECKOUT_ORDER) lockCheckoutOrder(tx.getReferenceOrderId());
        entityManager.refresh(tx, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        entityManager.refresh(attempt, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
    }

    private void validateDiningForPayment(com.godavariskitchen.entity.DineInOrder order) {
        if (order.getStatus() == com.godavariskitchen.enums.DineInOrderStatus.CANCELLED) {
            throw new IllegalStateException("Cancelled dining orders cannot be paid.");
        }
        if (Boolean.TRUE.equals(order.getPreOrder()) && order.getRequiredAdvanceAmount() == null
                && order.getRemainingBalanceAmount().signum() > 0) {
            throw new IllegalStateException("Existing preorder requires staff reconciliation before payment.");
        }
        if (order.getReservationId() != null) {
            var reservation = entityManager.find(com.godavariskitchen.entity.ReserveTable.class, order.getReservationId());
            if (reservation == null || reservation.getStatus() == com.godavariskitchen.enums.ReservationStatus.CANCELLED
                    || (reservation.getStatus() == com.godavariskitchen.enums.ReservationStatus.COMPLETED
                            && order.getRemainingBalanceAmount().signum() > 0)) {
                throw new IllegalStateException("Reservation is no longer active.");
            }
        }
    }

    private PaymentTransactionResponse resumeDining(PaymentTransaction tx,
            com.godavariskitchen.entity.DineInOrder order, PaymentMode mode) {
        if (tx.getStatus() == PaymentStatus.REFUNDED || tx.getStatus() == PaymentStatus.PARTIALLY_REFUNDED
                || tx.getStatus() == PaymentStatus.REFUND_INITIATED || tx.getStatus() == PaymentStatus.CANCELLED) {
            throw new IllegalStateException("Contact the restaurant about this payment.");
        }
        if (tx.getBalanceDue().signum() == 0) return mapToResponse(tx, "Dining bill is fully paid.");
        if (!isRazorpayPaymentMode(mode) && mode != PaymentMode.SPLIT_PARTIAL) {
            throw new IllegalArgumentException("Choose a Razorpay payment mode.");
        }
        PaymentAttempt pending = tx.getAttempts().stream()
                .filter(a -> a.getStatus() == PaymentStatus.CREATED
                        || a.getStatus() == PaymentStatus.PENDING || a.getStatus() == PaymentStatus.FAILED)
                .reduce((a, b) -> b).orElse(null);
        if (pending != null) {
            if (activeCheckoutAmount(tx) == null
                    || !java.util.Objects.equals(pending.getRazorpayOrderId(), tx.getRazorpayOrderId())) {
                throw new IllegalStateException("Existing checkout requires staff reconciliation.");
            }
            return mapToResponse(tx, "Complete or retry the existing Razorpay checkout.");
        }
        if (order.getStatus() != com.godavariskitchen.enums.DineInOrderStatus.SERVED) {
            return mapToResponse(tx, "Advance received. Remaining balance is due after service.");
        }
        int next = tx.getAttempts().size() + 1;
        String gatewayOrder = createGatewayOrder(tx.getBalanceDue(), tx.getInternalTransactionRef() + "-B" + next,
                tx.getOrderType(), tx.getReferenceOrderId());
        tx.addAttempt(PaymentAttempt.builder().attemptNumber(next).razorpayOrderId(gatewayOrder)
                .paymentMode(mode).amount(tx.getBalanceDue()).status(PaymentStatus.CREATED)
                .signatureVerified(false).build());
        tx.setRazorpayOrderId(gatewayOrder);
        tx.setPaymentMode(mode);
        tx.setStatus(PaymentStatus.PENDING);
        tx.setSignatureVerified(false);
        tx.setRazorpayPaymentId(null);
        tx.setRazorpaySignature(null);
        return mapToResponse(paymentRepository.save(tx), "Checkout created for the remaining dining balance.");
    }

    private void requireCaptureFits(PaymentTransaction tx, BigDecimal amount) {
        if (tx.getOrderType() == PaymentOrderType.CHECKOUT_ORDER) {
            var checkout = lockCheckoutOrder(tx.getReferenceOrderId());
            validateCheckoutLedger(checkout, tx);
            BigDecimal required = CheckoutAdvancePolicy.requiredAdvance(checkout.getTotalAmount());
            if (tx.getAmountPaid().signum() != 0 || amount.compareTo(required) != 0) {
                throw new IllegalStateException("Checkout advance does not match the required 50%.");
            }
            // A real late capture is still recorded for reconciliation even when
            // the order was cancelled. It must never reopen a cancelled order.
        }
        if (amount.signum() <= 0 || amount.compareTo(tx.getBalanceDue()) > 0
                || tx.getTotalRefundedAmount().signum() > 0) {
            throw new IllegalStateException("Payment needs staff reconciliation; amount exceeds outstanding balance.");
        }
    }

    private void requireCapturedGatewayPayment(String orderId, String paymentId, BigDecimal amount) {
        if (!isRazorpayConfigured()) throw new IllegalStateException("Razorpay is not configured.");
        try {
            RazorpayClient client = new RazorpayClient(razorpayKeyId.trim(), razorpayKeySecret.trim());
            com.razorpay.Payment payment = client.payments.fetch(paymentId);
            String capturedStatus = payment.get("status");
            String linkedOrder = payment.get("order_id");
            String currency = payment.get("currency");
            Number paid = payment.get("amount");
            if (!"captured".equals(capturedStatus) || !orderId.equals(linkedOrder) || !"INR".equals(currency)
                    || paid == null || paid.longValue() != amount.movePointRight(2).longValueExact()) {
                throw new IllegalStateException("Payment is not captured for the expected order and amount. Refresh payment status.");
            }
        } catch (com.razorpay.RazorpayException ex) {
            throw new IllegalStateException("Unable to verify the captured payment. Please refresh or retry verification.", ex);
        }
    }

    private void syncDiningPayment(PaymentTransaction tx) {
        if (tx.getOrderType() != PaymentOrderType.DINE_IN_TABLE) return;
        var order = lockDining(tx.getReferenceOrderId());
        if (!java.util.Objects.equals(order.getCustomerId(), tx.getCustomerId())
                || order.getGrandTotalAmount().compareTo(tx.getTotalOrderAmount()) != 0) {
            throw new IllegalStateException("Dining payment reference does not match the saved bill.");
        }
        // The advance field records only the booking advance, not later installments.
        if (Boolean.TRUE.equals(order.getPreOrder()) && order.getRequiredAdvanceAmount() != null) {
            order.setAdvancePaidAmount(tx.getAmountPaid().min(order.getRequiredAdvanceAmount()));
        }
        order.setRemainingBalanceAmount(tx.getBalanceDue());
        order.setPaymentMethod(tx.getPaymentMode().name());
        order.setPaymentStatus(tx.getBalanceDue().signum() == 0 ? PaymentStatus.PAID : PaymentStatus.PARTIALLY_PAID);
        if (tx.getBalanceDue().signum() == 0 && order.getStatus() == com.godavariskitchen.enums.DineInOrderStatus.SERVED) {
            order.setStatus(com.godavariskitchen.enums.DineInOrderStatus.COMPLETED);
        }
    }

    private PaymentTransaction findById(Long paymentId) {
        PaymentTransaction tx = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment transaction not found with ID: " + paymentId));
        com.godavariskitchen.security.CustomerScope.requireOwner(tx.getCustomerId());
        return tx;
    }

    private BigDecimal activeCheckoutAmount(PaymentTransaction tx) {
        if (tx.getAttempts() == null || tx.getRazorpayOrderId() == null || tx.getBalanceDue() == null
                || tx.getBalanceDue().signum() <= 0
                || tx.getStatus() == PaymentStatus.REFUND_INITIATED
                || tx.getStatus() == PaymentStatus.REFUNDED
                || tx.getStatus() == PaymentStatus.PARTIALLY_REFUNDED
                || tx.getStatus() == PaymentStatus.CANCELLED) return null;
        return tx.getAttempts().stream()
                .filter(a -> java.util.Objects.equals(a.getRazorpayOrderId(), tx.getRazorpayOrderId())
                        && (a.getStatus() == PaymentStatus.PENDING || a.getStatus() == PaymentStatus.CREATED || a.getStatus() == PaymentStatus.FAILED))
                .map(PaymentAttempt::getAmount)
                .filter(a -> a != null && a.signum() > 0 && a.compareTo(tx.getBalanceDue()) <= 0)
                .findFirst().orElse(null);
    }

    private PaymentTransactionResponse mapToResponse(PaymentTransaction tx, String message) {
        String sandboxHint = null;

        List<PaymentInstallmentResponse> installmentDtos = tx.getInstallments() != null
                ? tx.getInstallments().stream()
                        .map(i -> PaymentInstallmentResponse.builder()
                                .id(i.getId())
                                .installmentNumber(i.getInstallmentNumber())
                                .amount(i.getAmount())
                                .paymentMode(i.getPaymentMode())
                                .status(i.getStatus())
                                .razorpayOrderId(i.getRazorpayOrderId())
                                .razorpayPaymentId(i.getRazorpayPaymentId())
                                .note(i.getNote())
                                .paidAt(i.getPaidAt())
                                .build())
                        .collect(Collectors.toList())
                : List.of();

        List<PaymentRefundResponse> refundDtos = tx.getRefunds() != null
                ? tx.getRefunds().stream()
                        .map(r -> PaymentRefundResponse.builder()
                                .id(r.getId())
                                .razorpayRefundId(r.getRazorpayRefundId())
                                .refundAmount(r.getRefundAmount())
                                .status(r.getStatus())
                                .reason(r.getReason())
                                .initiatedBy(r.getInitiatedBy())
                                .processedAt(r.getProcessedAt())
                                .build())
                        .collect(Collectors.toList())
                : List.of();

        return PaymentTransactionResponse.builder()
                .id(tx.getId())
                .internalTransactionRef(tx.getInternalTransactionRef())
                .invoiceNumber(tx.getInvoiceNumber())
                .receiptNumber(tx.getReceiptNumber())
                .customerId(tx.getCustomerId())
                .customerName(tx.getCustomerName())
                .customerEmail(tx.getCustomerEmail())
                .customerPhone(tx.getCustomerPhone())
                .orderType(tx.getOrderType())
                .referenceOrderId(tx.getReferenceOrderId())
                .paymentMode(tx.getPaymentMode())
                .status(tx.getStatus())
                .currency(tx.getCurrency())
                .taxableAmount(tx.getTaxableAmount())
                .cgstAmount(tx.getCgstAmount())
                .sgstAmount(tx.getSgstAmount())
                .totalOrderAmount(tx.getTotalOrderAmount())
                .amountPaid(tx.getAmountPaid())
                .balanceDue(tx.getBalanceDue())
                .checkoutAmount(activeCheckoutAmount(tx))
                .totalRefundedAmount(tx.getTotalRefundedAmount())
                .partialPaymentAllowed(tx.getPartialPaymentAllowed())
                .razorpayKeyId(razorpayKeyId)
                .razorpayOrderId(tx.getRazorpayOrderId())
                .razorpayPaymentId(tx.getRazorpayPaymentId())
                .sandboxTestSignatureHint(sandboxHint)
                .signatureVerified(tx.getSignatureVerified())
                .gatewayMode(tx.getGatewayMode())
                .upiVpaOrCardLast4(tx.getUpiVpaOrCardLast4())
                .retryCount(tx.getRetryCount())
                .lastRetryAt(tx.getLastRetryAt())
                .failureCode(tx.getFailureCode())
                .failureReason(tx.getFailureReason())
                .emailInvoiceSent(tx.getEmailInvoiceSent())
                .emailInvoiceSentAt(tx.getEmailInvoiceSentAt())
                .whatsappConfirmationSent(tx.getWhatsappConfirmationSent())
                .whatsappConfirmationSentAt(tx.getWhatsappConfirmationSentAt())
                .whatsappMessageId(tx.getWhatsappMessageId())
                .paidAt(tx.getPaidAt())
                .installments(installmentDtos)
                .refunds(refundDtos)
                .statusMessage(message)
                .createdAt(tx.getCreatedAt())
                .updatedAt(tx.getUpdatedAt())
                .build();
    }
}