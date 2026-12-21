
package com.godavariskitchen.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.InvoiceHistoryRequest;
import com.godavariskitchen.dto.response.InvoiceHistoryResponse;
import com.godavariskitchen.entity.InvoiceHistory;
import com.godavariskitchen.entity.Order;
import com.godavariskitchen.enums.InvoiceStatus;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.InvoiceHistoryRepository;
import com.godavariskitchen.service.EmailService;
import com.godavariskitchen.service.InvoiceHistoryService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class InvoiceHistoryServiceImpl
        implements InvoiceHistoryService {

    private final InvoiceHistoryRepository invoiceHistoryRepository;
    private final EmailService emailService;

    // ==========================================
    // GET INVOICE HISTORY
    // ==========================================

    @Override
    public List<InvoiceHistoryResponse> getInvoiceHistory(
            Long customerId,
            InvoiceHistoryRequest request) {

        List<InvoiceHistory> invoices =
                invoiceHistoryRepository
                        .findByCustomerIdOrderByInvoiceDateDesc(
                                customerId
                        );

        // OPTIONAL STATUS FILTERING

        if (request != null
                && request.getStatus() != null
                && !request.getStatus().isBlank()) {

            InvoiceStatus status;

            try {

                status = InvoiceStatus.valueOf(
                        request.getStatus()
                                .trim()
                                .toUpperCase()
                );

            } catch (IllegalArgumentException exception) {

                throw new IllegalArgumentException(
                        "Invalid invoice status: "
                                + request.getStatus()
                );
            }

            invoices = invoices.stream()
                    .filter(invoice ->
                            invoice.getStatus() == status)
                    .collect(Collectors.toList());
        }

        // CONVERT ENTITY TO RESPONSE

        return invoices.stream()
                .map(InvoiceHistoryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    // ==========================================
    // GET SINGLE INVOICE
    // ==========================================

    @Override
    public InvoiceHistoryResponse getInvoiceById(
            Long customerId,
            Long invoiceId) {

        InvoiceHistory invoiceHistory =
                invoiceHistoryRepository
                        .findByIdAndCustomerId(
                                invoiceId,
                                customerId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Invoice not found for this customer"
                                ));

        return InvoiceHistoryResponse
                .fromEntity(invoiceHistory);
    }

    // ==========================================
    // CREATE INVOICE FROM ORDER
    // ==========================================

    @Override
    @Transactional
    public InvoiceHistoryResponse createInvoice(
            Order order) {

        // VALIDATE ORDER

        if (order == null) {

            throw new IllegalArgumentException(
                    "Order cannot be null"
            );
        }

        if (order.getId() == null) {

            throw new IllegalArgumentException(
                    "Order ID cannot be null"
            );
        }

        if (order.getCustomerId() == null) {

            throw new IllegalArgumentException(
                    "Customer ID cannot be null"
            );
        }

        if (order.getTotalAmount() == null) {

            throw new IllegalArgumentException(
                    "Order total amount cannot be null"
            );
        }

        // CHECK DUPLICATE INVOICE

        boolean invoiceExists =
                invoiceHistoryRepository
                        .findByOrderId(order.getId())
                        .isPresent();

        if (invoiceExists) {

            throw new IllegalArgumentException(
                    "Invoice already exists for this order"
            );
        }

        // CURRENT DATE/TIME

        LocalDateTime now =
                LocalDateTime.now();

        // AMOUNT CALCULATION

        /*
         * The current Order entity contains totalAmount.
         *
         * Therefore:
         * subtotal       = order total
         * taxAmount      = 0
         * discountAmount = 0
         */

        BigDecimal subtotal =
                order.getTotalAmount();

        BigDecimal taxAmount =
                BigDecimal.ZERO;

        BigDecimal discountAmount =
                BigDecimal.ZERO;

        BigDecimal totalAmount =
                subtotal
                        .add(taxAmount)
                        .subtract(discountAmount);

        // GENERATE INVOICE NUMBER

        String invoiceNumber =
                generateInvoiceNumber(
                        order,
                        now
                );

        // CREATE INVOICE ENTITY

        InvoiceHistory invoiceHistory =
                InvoiceHistory.builder()
                        .customerId(
                                order.getCustomerId()
                        )
                        .orderId(
                                order.getId()
                        )
                        .invoiceNumber(
                                invoiceNumber
                        )
                        .subtotal(
                                subtotal
                        )
                        .taxAmount(
                                taxAmount
                        )
                        .discountAmount(
                                discountAmount
                        )
                        .totalAmount(
                                totalAmount
                        )
                        .status(
                                InvoiceStatus.GENERATED
                        )
                        .invoiceDate(
                                now
                        )
                        .createdAt(
                                now
                        )
                        .updatedAt(
                                now
                        )
                        .build();

        // SAVE INVOICE

        InvoiceHistory savedInvoice =
                invoiceHistoryRepository.save(
                        invoiceHistory
                );

        // SEND INVOICE EMAIL
        // Feature #250

        if (order.getUser() != null
                && order.getUser().getEmail() != null
                && !order.getUser().getEmail().isBlank()) {

            emailService.sendInvoiceEmail(
                    order.getUser().getEmail(),
                    savedInvoice.getInvoiceNumber(),
                    savedInvoice.getTotalAmount()
            );
        }

        // ENTITY TO RESPONSE

        return InvoiceHistoryResponse
                .fromEntity(savedInvoice);
    }

    // ==========================================
    // GENERATE INVOICE NUMBER
    // ==========================================

    private String generateInvoiceNumber(
            Order order,
            LocalDateTime dateTime) {

        String date =
                dateTime.format(
                        DateTimeFormatter.ofPattern(
                                "yyyyMMdd"
                        )
                );

        return "INV-"
                + date
                + "-"
                + order.getId();
    }
}
