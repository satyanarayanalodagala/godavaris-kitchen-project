package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.CreatePaymentOrderRequest;
import com.godavariskitchen.dto.request.PartialPaymentRequest;
import com.godavariskitchen.dto.request.PaymentRetryRequest;
import com.godavariskitchen.dto.request.RecordFailedPaymentRequest;
import com.godavariskitchen.dto.request.RefundPaymentRequest;
import com.godavariskitchen.dto.request.VerifyPaymentRequest;
import com.godavariskitchen.dto.request.WhatsAppReceiptRequest;
import com.godavariskitchen.dto.response.ApiResponse;
import com.godavariskitchen.dto.response.PaymentNotificationResponse;
import com.godavariskitchen.dto.response.PaymentStatusResponse;
import com.godavariskitchen.dto.response.PaymentTransactionResponse;
import com.godavariskitchen.dto.response.SignatureVerificationResponse;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.PaymentStatus;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.PaymentManagementService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentManagementController {

    private final PaymentManagementService paymentService;

    private <T> ApiResponse<T> okResponse(String message, T data) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setSuccess(true);
        response.setMessage(message);
        response.setData(data);
        return response;
    }

    /**
     * Returns true when the authenticated principal has one of the supplied roles.
     * Spring Security authorities normally use the ROLE_ prefix.
     */
    private boolean hasAnyRole(Authentication authentication, String... roles) {
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }

        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String granted = authority.getAuthority();

            for (String role : roles) {
                if (("ROLE_" + role).equals(granted) || role.equals(granted)) {
                    return true;
                }
            }
        }

        return false;
    }

    // ==========================================
    // #134 RAZORPAY INTEGRATION, #135 ONLINE PAYMENT & #136 PARTIAL PAYMENT
    // ==========================================
    @PostMapping("/initiate")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> initiatePaymentOrder(
            @Valid @RequestBody CreatePaymentOrderRequest request) {

        PaymentTransactionResponse data = paymentService.initiatePaymentOrder(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(okResponse("Payment order initiated successfully", data));
    }

    // ==========================================
    // #136 PARTIAL PAYMENT (SPLIT / INSTALLMENT BALANCE)
    // ==========================================
    @PostMapping("/{paymentId}/partial")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> recordPartialInstallment(
            @PathVariable Long paymentId,
            @Valid @RequestBody PartialPaymentRequest request) {

        PaymentTransactionResponse data = paymentService.recordPartialInstallment(paymentId, request);

        return ResponseEntity.ok(okResponse("Partial payment installment recorded", data));
    }

    // ==========================================
    // #137 PAYMENT VERIFICATION & #148 SECURE SIGNATURE VERIFICATION
    // ==========================================
    @PostMapping("/verify-signature")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<SignatureVerificationResponse>> verifyPaymentSignature(
            @Valid @RequestBody VerifyPaymentRequest request) {

        SignatureVerificationResponse data = paymentService.verifyPaymentSignature(request);

        return ResponseEntity.ok(okResponse("Payment cryptographic verification processed", data));
    }

    // ==========================================
    // #148 RAZORPAY SERVER-TO-SERVER WEBHOOK (PUBLIC ENDPOINT)
    // ==========================================
    @PostMapping("/webhook/razorpay")
    public ResponseEntity<ApiResponse<SignatureVerificationResponse>> handleRazorpayWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String webhookSignature) {

        SignatureVerificationResponse data =
                paymentService.verifyWebhookSignature(rawPayload, webhookSignature);

        return ResponseEntity.ok(okResponse("Razorpay webhook verified successfully", data));
    }

    // ==========================================
    // #138 PAYMENT RETRY
    // ==========================================
    @PostMapping("/{paymentId}/retry")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> retryFailedPayment(
            @PathVariable Long paymentId,
            @RequestBody(required = false) PaymentRetryRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Authentication authentication) {

        /*
         * Customers may retry only their own payment.
         * Authorized operational roles may retry payments as part of their duties.
         */
        boolean operationalUser = hasAnyRole(
                authentication, "ADMIN", "MANAGER", "RESTAURANT_MANAGER", "STAFF");

        if (!operationalUser) {
            if (userDetails == null) {
                throw new AccessDeniedException("Authenticated customer details are required.");
            }

            PaymentTransactionResponse existingPayment =
                    paymentService.getTransactionDetails(paymentId);

            if (existingPayment.getCustomerId() == null
                    || !existingPayment.getCustomerId().equals(userDetails.getUserId())) {
                // Do not reveal whether another customer's payment ID exists.
                throw new AccessDeniedException(
                        "You are not authorized to retry this payment.");
            }
        }

        PaymentTransactionResponse data =
                paymentService.retryFailedPayment(paymentId, request);

        return ResponseEntity.ok(okResponse("Payment retry order initialized", data));
    }

    // ==========================================
    // #139 REFUND (FULL OR PARTIAL)
    // ==========================================
    @PostMapping("/{paymentId}/refund")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER')")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> processRefund(
            @PathVariable Long paymentId,
            @Valid @RequestBody RefundPaymentRequest request) {

        PaymentTransactionResponse data = paymentService.processRefund(paymentId, request);

        return ResponseEntity.ok(okResponse("Payment refund processed successfully", data));
    }

    // ==========================================
    // #140 PAYMENT HISTORY
    // ==========================================
    @GetMapping("/customer/{customerId}/history")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<PaymentTransactionResponse>>> getCustomerPaymentHistory(
            @PathVariable Long customerId,
            @RequestParam(required = false) PaymentStatus status) {

        List<PaymentTransactionResponse> data =
                paymentService.getCustomerPaymentHistory(customerId, status);

        return ResponseEntity.ok(okResponse("Customer payment history retrieved", data));
    }

    @GetMapping("/order/{orderType}/{referenceOrderId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<PaymentTransactionResponse>>> getOrderPayments(
            @PathVariable PaymentOrderType orderType,
            @PathVariable Long referenceOrderId) {

        List<PaymentTransactionResponse> data =
                paymentService.getOrderPayments(orderType, referenceOrderId);

        return ResponseEntity.ok(okResponse("Order payment records retrieved", data));
    }

    // ==========================================
    // #141 PAYMENT STATUS
    // ==========================================
    @GetMapping("/{paymentId}/status")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<PaymentStatusResponse>> getPaymentStatus(
            @PathVariable Long paymentId) {

        PaymentStatusResponse data = paymentService.getPaymentStatus(paymentId);

        return ResponseEntity.ok(okResponse("Payment status retrieved", data));
    }

    // ==========================================
    // #142 FAILED PAYMENT HANDLING
    // ==========================================
    @PostMapping("/{paymentId}/record-failure")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> recordFailedPayment(
            @PathVariable Long paymentId,
            @Valid @RequestBody RecordFailedPaymentRequest request) {

        PaymentTransactionResponse data =
                paymentService.recordFailedPayment(paymentId, request);

        return ResponseEntity.ok(okResponse("Failed payment recorded for retry tracking", data));
    }

    // ==========================================
    // #143 TRANSACTION DETAILS
    // ==========================================
    @GetMapping("/{paymentId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> getTransactionDetails(
            @PathVariable Long paymentId) {

        PaymentTransactionResponse data = paymentService.getTransactionDetails(paymentId);

        return ResponseEntity.ok(okResponse("Transaction details retrieved", data));
    }

    @GetMapping("/reference/{transactionRef}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> getTransactionByRef(
            @PathVariable String transactionRef) {

        PaymentTransactionResponse data = paymentService.getTransactionByRef(transactionRef);

        return ResponseEntity.ok(okResponse("Transaction details retrieved by reference", data));
    }

    // ==========================================
    // #144 PDF INVOICE (BINARY PDF DOWNLOAD)
    // ==========================================
    @GetMapping(value = "/{paymentId}/invoice/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<byte[]> downloadTaxInvoicePdf(@PathVariable Long paymentId) {

        byte[] pdfBytes = paymentService.generateTaxInvoicePdf(paymentId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("Godavaris_Kitchen_Invoice_" + paymentId + ".pdf")
                .build());

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    // ==========================================
    // #145 EMAIL INVOICE
    // ==========================================
    @PostMapping("/{paymentId}/invoice/email")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<PaymentNotificationResponse>> sendEmailInvoice(
            @PathVariable Long paymentId) {

        PaymentNotificationResponse data = paymentService.sendEmailInvoice(paymentId);

        return ResponseEntity.ok(okResponse("GST PDF invoice dispatched via email", data));
    }

    // ==========================================
    // #146 WHATSAPP CONFIRMATION
    // ==========================================
    @PostMapping({"/{paymentId}/whatsapp-confirmation", "/{paymentId}/whatsapp/confirm"})
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<PaymentNotificationResponse>> sendWhatsAppConfirmation(
            @PathVariable Long paymentId,
            @RequestBody(required = false) WhatsAppReceiptRequest request) {

        PaymentNotificationResponse data =
                paymentService.sendWhatsAppConfirmation(paymentId, request);

        return ResponseEntity.ok(okResponse("WhatsApp payment confirmation dispatched", data));
    }

    // ==========================================
    // #147 RECEIPT DOWNLOAD (BINARY PDF DOWNLOAD)
    // ==========================================
    @GetMapping(value = "/{paymentId}/receipt/download", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<byte[]> downloadPaymentReceiptPdf(@PathVariable Long paymentId) {

        byte[] pdfBytes = paymentService.generatePaymentReceiptPdf(paymentId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("Godavaris_Kitchen_Receipt_" + paymentId + ".pdf")
                .build());

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
