package com.godavariskitchen.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.DineInOrderCreateRequest;
import com.godavariskitchen.dto.request.DineInOrderItemRequest;
import com.godavariskitchen.dto.request.DineInReorderRequest;
import com.godavariskitchen.dto.request.DiningFeedbackRequest;
import com.godavariskitchen.dto.request.PreOrderFoodRequest;
import com.godavariskitchen.dto.request.RemainingPaymentRequest;

import com.godavariskitchen.dto.response.DineInInvoiceResponse;
import com.godavariskitchen.dto.response.DineInOrderItemResponse;
import com.godavariskitchen.dto.response.DineInOrderResponse;
import com.godavariskitchen.dto.response.TableBillResponse;

import com.godavariskitchen.entity.DineInOrder;
import com.godavariskitchen.entity.DineInOrderItem;
import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.entity.PaymentInstallment;
import com.godavariskitchen.entity.ReserveTable;
import com.godavariskitchen.entity.RestaurantTable;

import com.godavariskitchen.enums.DineInOrderStatus;
import com.godavariskitchen.enums.PaymentMode;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.PaymentStatus;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.enums.TableStatus;

import com.godavariskitchen.exception.ResourceNotFoundException;

import com.godavariskitchen.repository.DineInOrderRepository;
import com.godavariskitchen.repository.MenuRepository;
import com.godavariskitchen.repository.PaymentTransactionRepository;
import com.godavariskitchen.repository.ReserveTableRepository;
import com.godavariskitchen.repository.RestaurantTableRepository;

import com.godavariskitchen.security.CustomerScope;

import com.godavariskitchen.service.DineInOrderService;
import com.godavariskitchen.service.SystemSettingsService;

import com.godavariskitchen.util.DineInAdvancePolicy;
import com.godavariskitchen.util.MenuAvailability;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class DineInOrderServiceImpl implements DineInOrderService {

    private final DineInOrderRepository dineInOrderRepository;
    private final MenuRepository menuRepository;
    private final ReserveTableRepository reserveTableRepository;
    private final RestaurantTableRepository restaurantTableRepository;

    private final SystemSettingsService systemSettingsService;
    private final PaymentTransactionRepository paymentRepository;
    private final EntityManager entityManager;

    private static final BigDecimal CGST_RATE =
            new BigDecimal("0.025");

    private static final BigDecimal SGST_RATE =
            new BigDecimal("0.025");

    private static final Set<String> VALID_PAYMENT_METHODS =
            Set.of("UPI", "CARD", "CASH");

    // ==================================================
    // FEATURE #104: PRE-ORDER FOOD
    // ==================================================

    @Override
    public DineInOrderResponse createPreOrder(
            PreOrderFoodRequest request) {

        ReserveTable reservation = entityManager.find(
                ReserveTable.class,
                request.getReservationId(),
                LockModeType.PESSIMISTIC_WRITE
        );

        if (reservation == null) {
            throw new ResourceNotFoundException(
                    "Reservation not found."
            );
        }

        CustomerScope.requireOwner(
                reservation.getCustomerId()
        );

        // Food pre-booking requires a confirmed reservation.

        if (reservation.getStatus()
                != ReservationStatus.CONFIRMED) {

            throw new IllegalStateException(
                    "Food pre-order requires a confirmed reservation."
            );
        }

        if (request.getCustomerId() != null
                && !request.getCustomerId().equals(
                        reservation.getCustomerId())) {

            throw new IllegalArgumentException(
                    "Pre-order must belong to the reservation customer."
            );
        }

        LocalDateTime reservationDateTime =
                LocalDateTime.of(
                        reservation.getReservationDate(),
                        reservation.getReservationTime()
                );

        if (!reservationDateTime.isAfter(
                LocalDateTime.now())) {

            throw new IllegalStateException(
                    "Use live dining orders after the reservation time."
            );
        }

        // Prevent multiple food pre-orders
        // for the same reservation.

        boolean existingPreOrder =
                dineInOrderRepository
                        .findByReservationIdOrderByCreatedAtDesc(
                                reservation.getId()
                        )
                        .stream()
                        .anyMatch(order ->
                                Boolean.TRUE.equals(
                                        order.getPreOrder()
                                )
                                && order.getStatus()
                                        != DineInOrderStatus.CANCELLED
                        );

        if (existingPreOrder) {

            throw new IllegalStateException(
                    "A food pre-order already exists for this reservation. "
                    + "Open your existing food booking."
            );
        }

        // The customer cannot declare a payment
        // successful by submitting an amount.

        if (request.getAdvancePaidAmount() != null
                && request.getAdvancePaidAmount().signum() != 0) {

            throw new IllegalArgumentException(
                    "Do not submit a paid amount directly. "
                    + "Complete the verified payment checkout."
            );
        }

        Long customerId = reservation.getCustomerId();
        Long tableId = reservation.getTableId();

        String tableNumber = null;

        if (tableId != null) {

            tableNumber = restaurantTableRepository
                    .findById(tableId)
                    .map(RestaurantTable::getTableNumber)
                    .orElse(null);
        }

        DineInOrder order = DineInOrder.builder()

                .orderNumber(generateOrderNumber("PRE"))
                .customerId(customerId)
                .reservationId(reservation.getId())
                .tableId(tableId)
                .tableNumber(tableNumber)

                .preOrder(true)
                .status(DineInOrderStatus.PRE_ORDERED)
                .paymentStatus(PaymentStatus.UNPAID)

                .specialInstructions(
                        request.getSpecialInstructions()
                )

                .build();

        // Calculate actual item prices and taxes.

        populateItemsAndTaxes(
                order,
                request.getItems()
        );

        // Get the configured reservation advance percentage.
        // Our project default is 50%.

        BigDecimal advancePercentage =
                systemSettingsService
                        .getPublicSettings()
                        .getReservationAdvancePercentage();

        BigDecimal requiredAdvance =
                DineInAdvancePolicy.requiredAmount(
                        order.getGrandTotalAmount(),
                        advancePercentage
                );

        // Store the required advance separately
        // from the actual verified payment.

        order.setRequiredAdvanceAmount(requiredAdvance);

        order.setAdvancePaidAmount(
                BigDecimal.ZERO.setScale(2)
        );

        order.setRemainingBalanceAmount(
                order.getGrandTotalAmount()
        );

        order.setPaymentStatus(PaymentStatus.UNPAID);

        DineInOrder saved =
                dineInOrderRepository.save(order);

        dineInOrderRepository.flush();

        DineInOrderResponse response =
                mapToResponse(saved);

        response.setStatusMessage(
                "Food booking created successfully. "
                + "Advance of ₹" + requiredAdvance
                + " must be verified before food preparation."
        );

        return response;
    }

    // ==================================================
    // FEATURE #105: LIVE DINE-IN ORDER CREATION
    // ==================================================

    @Override
    public DineInOrderResponse createDineInOrder(
            DineInOrderCreateRequest request) {

        Long effectiveCustomerId =
                request.getCustomerId();

        // Reservation customers can create live orders
        // only after restaurant check-in.

        if (request.getReservationId() != null) {

            ReserveTable booking = entityManager.find(
                    ReserveTable.class,
                    request.getReservationId(),
                    LockModeType.PESSIMISTIC_WRITE
            );

            if (booking == null) {

                throw new ResourceNotFoundException(
                        "Reservation not found."
                );
            }

            CustomerScope.requireOwner(
                    booking.getCustomerId()
            );

            if (booking.getStatus()
                    != ReservationStatus.CHECKED_IN
                    || !Objects.equals(
                            booking.getTableId(),
                            request.getTableId()
                    )) {

                throw new IllegalArgumentException(
                        "Select the checked-in table for this reservation."
                );
            }

            if (effectiveCustomerId != null
                    && !effectiveCustomerId.equals(
                            booking.getCustomerId()
                    )) {

                throw new IllegalArgumentException(
                        "Customer does not match the reservation."
                );
            }

            effectiveCustomerId =
                    booking.getCustomerId();

        } else {

            if (CustomerScope.isCustomer()) {

                throw new IllegalArgumentException(
                        "A checked-in reservation is required."
                );
            }

            // Staff can create walk-in dining orders.

            CustomerScope.requireStaff();
        }

        RestaurantTable table =
                restaurantTableRepository
                        .findById(request.getTableId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Restaurant table not found with ID: "
                                        + request.getTableId()
                                )
                        );

        if (!Boolean.TRUE.equals(table.getActive())) {

            throw new IllegalStateException(
                    "Table " + table.getTableNumber()
                    + " is inactive and cannot accept orders."
            );
        }

        if (table.getStatus()
                == TableStatus.OUT_OF_SERVICE) {

            throw new IllegalStateException(
                    "Table " + table.getTableNumber()
                    + " is currently out of service."
            );
        }

        if (table.getStatus() == TableStatus.AVAILABLE) {

            table.setStatus(TableStatus.OCCUPIED);

            restaurantTableRepository.save(table);
        }

        DineInOrder order = DineInOrder.builder()

                .orderNumber(generateOrderNumber("DIN"))
                .customerId(effectiveCustomerId)
                .reservationId(request.getReservationId())
                .tableId(table.getId())
                .tableNumber(table.getTableNumber())

                .preOrder(false)
                .status(DineInOrderStatus.PREPARING)
                .paymentStatus(PaymentStatus.UNPAID)

                .specialInstructions(
                        request.getSpecialInstructions()
                )

                .build();

        populateItemsAndTaxes(
                order,
                request.getItems()
        );

        // Live dining orders do not require
        // a food pre-booking advance.

        order.setAdvancePaidAmount(
                BigDecimal.ZERO.setScale(
                        2,
                        RoundingMode.HALF_UP
                )
        );

        order.setRemainingBalanceAmount(
                order.getGrandTotalAmount()
        );

        DineInOrder saved =
                dineInOrderRepository.save(order);

        dineInOrderRepository.flush();

        DineInOrderResponse response =
                mapToResponse(saved);

        response.setStatusMessage(
                "Live dine-in order placed for Table "
                + table.getTableNumber()
                + " and routed to the kitchen queue."
        );

        return response;
    }

    // ==================================================
    // FEATURE #106: ORDER STATUS
    // ==================================================

    @Override
    @Transactional(readOnly = true)
    public DineInOrderResponse getOrderStatus(Long orderId) {

        DineInOrder order =
                dineInOrderRepository.findById(orderId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Dine-in order not found with ID: "
                                        + orderId
                                )
                        );

        CustomerScope.requireOwner(
                order.getCustomerId()
        );

        String statusMessage = switch (order.getStatus()) {

            case PRE_ORDERED ->
                    advanceSatisfied(order)
                            ? "Required advance received. "
                              + "Preparation will be coordinated "
                              + "with your reservation."
                            : "Awaiting verified advance payment.";

            case PLACED ->
                    "Order received and queued for kitchen preparation.";

            case PREPARING ->
                    "Kitchen is preparing your dishes. Estimated time: "
                    + order.getEstimatedPrepMinutes()
                    + " minutes.";

            case READY ->
                    "Your food is ready for table service.";

            case SERVED ->
                    "Food has been served at Table "
                    + (order.getTableNumber() != null
                            ? order.getTableNumber()
                            : "assigned")
                    + ".";

            case COMPLETED ->
                    "Your order has been settled and completed.";

            case CANCELLED ->
                    "Your order has been cancelled.";
        };

        DineInOrderResponse response =
                mapToResponse(order);

        response.setStatusMessage(statusMessage);

        return response;
    }

    // ==================================================
    // FEATURE #107: KITCHEN QUEUE
    // ==================================================

    @Override
    @Transactional(readOnly = true)
    public List<DineInOrderResponse> getKitchenQueue() {

        CustomerScope.requireStaff();

        List<DineInOrderStatus> activeKitchenStatuses =
                List.of(
                        DineInOrderStatus.PRE_ORDERED,
                        DineInOrderStatus.PLACED,
                        DineInOrderStatus.PREPARING,
                        DineInOrderStatus.READY
                );

        return dineInOrderRepository

                .findByStatusInOrderByCreatedAtAsc(
                        activeKitchenStatuses
                )

                .stream()

                // Unpaid pre-orders cannot enter
                // the kitchen queue.

                .filter(this::advanceSatisfied)

                .map(order -> {

                    DineInOrderResponse response =
                            mapToResponse(order);

                    // Include the actual reservation schedule
                    // and current reservation status for staff.
                    if (order.getReservationId() != null) {

                        reserveTableRepository
                                .findById(order.getReservationId())

                                .ifPresent(reservation -> {

                                    response.setScheduledAt(
                                            LocalDateTime.of(
                                                    reservation.getReservationDate(),
                                                    reservation.getReservationTime()
                                            )
                                    );

                                    response.setReservationStatus(
                                            reservation.getStatus().name()
                                    );
                                });
                    }

                    // READY stays in the queue until served.
                    if (order.getStatus() == DineInOrderStatus.READY) {

                        response.setStatusMessage(
                                "Food is ready for table service. "
                                + "For reservations, guest check-in "
                                + "is required before serving."
                        );

                    } else {

                        response.setStatusMessage(
                                "In kitchen queue ("
                                + order.getStatus()
                                + ") — Estimated preparation: "
                                + order.getEstimatedPrepMinutes()
                                + " minutes."
                        );
                    }

                    return response;
                })

                // Only active reservations or live table orders.
                // Exclude cancelled, completed, pending and
                // missing reservations.

                .filter(response ->
                        response.getReservationId() == null

                        || ReservationStatus.CONFIRMED.name()
                                .equals(response.getReservationStatus())

                        || ReservationStatus.CHECKED_IN.name()
                                .equals(response.getReservationStatus())
                )

                // Live table orders first; scheduled orders
                // sorted by reservation time (earliest first).

                .sorted(
                        Comparator.comparing(
                                DineInOrderResponse::getScheduledAt,
                                Comparator.nullsFirst(
                                        Comparator.naturalOrder()
                                )
                        )
                )

                .toList();
    }

    // ==================================================
    // FEATURE #108: MARK FOOD READY
    // ==================================================

    @Override
    public DineInOrderResponse markOrderReady(Long orderId) {

        CustomerScope.requireStaff();

        DineInOrder order = entityManager.find(
                DineInOrder.class,
                orderId,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (order == null) {

            throw new ResourceNotFoundException(
                    "Dine-in order not found."
            );
        }

        if (order.getStatus()
                == DineInOrderStatus.CANCELLED) {

            throw new IllegalStateException(
                    "Cannot mark a cancelled order as ready."
            );
        }

        if (order.getStatus() == DineInOrderStatus.SERVED
                || order.getStatus()
                        == DineInOrderStatus.COMPLETED) {

            throw new IllegalStateException(
                    "Order is already "
                    + order.getStatus()
            );
        }

        if (order.getStatus() == DineInOrderStatus.READY) {

            throw new IllegalStateException(
                    "Order is already marked as ready."
            );
        }

        if (!advanceSatisfied(order)) {

            throw new IllegalStateException(
                    "Required advance payment has not been verified."
            );
        }

        order.setStatus(DineInOrderStatus.READY);
        order.setReadyAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        DineInOrder updated =
                dineInOrderRepository.save(order);

        dineInOrderRepository.flush();

        DineInOrderResponse response =
                mapToResponse(updated);

        response.setStatusMessage(
                "Order "
                + updated.getOrderNumber()
                + " is ready for table service."
        );

        return response;
    }

    // ==================================================
    // FEATURE #109: MARK FOOD SERVED
    // ==================================================

    @Override
    public DineInOrderResponse markOrderServed(Long orderId) {

        CustomerScope.requireStaff();

        DineInOrder order = entityManager.find(
                DineInOrder.class,
                orderId,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (order == null) {

            throw new ResourceNotFoundException(
                    "Dine-in order not found."
            );
        }

        if (order.getStatus()
                == DineInOrderStatus.CANCELLED) {

            throw new IllegalStateException(
                    "Cannot serve a cancelled order."
            );
        }

        if (order.getStatus() == DineInOrderStatus.SERVED
                || order.getStatus()
                        == DineInOrderStatus.COMPLETED) {

            throw new IllegalStateException(
                    "Order has already been served or completed."
            );
        }

        if (order.getStatus()
                != DineInOrderStatus.READY) {

            throw new IllegalStateException(
                    "Food must be marked READY before serving."
            );
        }

        if (!advanceSatisfied(order)) {

            throw new IllegalStateException(
                    "Required advance payment has not been verified."
            );
        }

        // Reserved-table customers must check in before
        // food can be marked as served.

        if (order.getReservationId() != null) {

            ReserveTable reservation =
                    reserveTableRepository
                            .findById(order.getReservationId())
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Reservation not found."
                                    )
                            );

            if (reservation.getStatus()
                    != ReservationStatus.CHECKED_IN

                    || !Objects.equals(
                            reservation.getTableId(),
                            order.getTableId()
                    )) {

                throw new IllegalStateException(
                        "Guest must check in at the assigned table "
                        + "before food is served."
                );
            }
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID) {

            order.setStatus(DineInOrderStatus.COMPLETED);

        } else {

            order.setStatus(DineInOrderStatus.SERVED);
        }

        order.setServedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        DineInOrder updated =
                dineInOrderRepository.save(order);

        dineInOrderRepository.flush();

        DineInOrderResponse response =
                mapToResponse(updated);

        response.setStatusMessage(
                "Order "
                + updated.getOrderNumber()
                + " has been served successfully at Table "
                + (updated.getTableNumber() != null
                        ? updated.getTableNumber()
                        : "assigned")
                + "."
        );

        return response;
    }

    // ==================================================
    // FEATURE #110: REMAINING PAYMENT
    // ==================================================

    @Override
    public DineInOrderResponse payRemainingBalance(
            Long orderId,
            RemainingPaymentRequest request) {

        // Only authorized staff can record received cash.
        // Online payment is handled by PaymentManagementService.

        CustomerScope.requireStaff();

        DineInOrder order = entityManager.find(
                DineInOrder.class,
                orderId,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (order == null) {

            throw new ResourceNotFoundException(
                    "Dine-in order not found."
            );
        }

        if (order.getStatus()
                == DineInOrderStatus.CANCELLED) {

            throw new IllegalStateException(
                    "Cannot collect payment for a cancelled order."
            );
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID

                || order.getRemainingBalanceAmount()
                        .compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "This order is already fully paid."
            );
        }

        if (order.getStatus()
                != DineInOrderStatus.SERVED) {

            throw new IllegalStateException(
                    "Remaining payment can be collected "
                    + "after food is served."
            );
        }

        String paymentMethod =
                validateAndNormalizePaymentMethod(
                        request.getPaymentMethod()
                );

        if (!"CASH".equals(paymentMethod)) {

            throw new IllegalArgumentException(
                    "Use verified online checkout for UPI or card."
            );
        }

        BigDecimal paymentAmount =
                request.getAmountPaid()
                        .setScale(
                                2,
                                RoundingMode.HALF_UP
                        );

        BigDecimal currentRemaining =
                order.getRemainingBalanceAmount()
                        .setScale(
                                2,
                                RoundingMode.HALF_UP
                        );

        if (paymentAmount.compareTo(
                currentRemaining) != 0) {

            throw new IllegalArgumentException(
                    "Collect exactly the outstanding balance of ₹"
                    + currentRemaining
            );
        }

        if (!advanceSatisfied(order)) {

            throw new IllegalStateException(
                    "Required advance has not been verified."
            );
        }

        // Synchronize the remaining cash payment
        // with the existing payment transaction.

        var ledger = paymentRepository

                .findByOrderTypeAndReferenceOrderIdOrderByCreatedAtDesc(
                        PaymentOrderType.DINE_IN_TABLE,
                        orderId
                );

        if (!ledger.isEmpty()) {

            if (ledger.size() != 1) {

                throw new IllegalStateException(
                        "Multiple payment records found. "
                        + "Staff reconciliation is required."
                );
            }

            var transaction = ledger.get(0);

            entityManager.refresh(
                    transaction,
                    LockModeType.PESSIMISTIC_WRITE
            );

            if (transaction.getBalanceDue()
                    .compareTo(currentRemaining) != 0

                    || transaction.getAttempts()
                            .stream()
                            .anyMatch(attempt ->
                                    attempt.getStatus()
                                            != PaymentStatus.CAPTURED
                            )) {

                throw new IllegalStateException(
                        "Reconcile the payment ledger or pending "
                        + "online checkout before collecting cash."
                );
            }

            PaymentInstallment installment =
                    PaymentInstallment.builder()

                            .installmentNumber(
                                    transaction
                                            .getInstallments()
                                            .size() + 1
                            )

                            .amount(paymentAmount)
                            .paymentMode(PaymentMode.CASH)
                            .status(PaymentStatus.CAPTURED)

                            .note(
                                    "Cash received by authorized restaurant staff"
                            )

                            .paidAt(LocalDateTime.now())
                            .build();

            transaction.addInstallment(installment);

            transaction.setAmountPaid(
                    transaction.getAmountPaid()
                            .add(paymentAmount)
            );

            transaction.setBalanceDue(
                    BigDecimal.ZERO.setScale(2)
            );

            transaction.setStatus(
                    PaymentStatus.CAPTURED
            );

            transaction.setPaidAt(
                    LocalDateTime.now()
            );

            paymentRepository.save(transaction);

        } else if (order.getRequiredAdvanceAmount() != null
                && order.getRequiredAdvanceAmount().signum() > 0) {

            throw new IllegalStateException(
                    "Verified advance payment record not found."
            );
        }

        BigDecimal updatedRemaining =
                BigDecimal.ZERO.setScale(2);

        order.setRemainingBalanceAmount(
                updatedRemaining
        );

        order.setPaymentMethod(paymentMethod);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setStatus(DineInOrderStatus.COMPLETED);
        order.setUpdatedAt(LocalDateTime.now());

        DineInOrder saved =
                dineInOrderRepository.save(order);

        dineInOrderRepository.flush();

        DineInOrderResponse response =
                mapToResponse(saved);

        response.setStatusMessage(
                "Payment of ₹"
                + paymentAmount
                + " received successfully. "
                + "Your dining bill is fully settled."
        );

        return response;
    }

    // ==================================================
    // FEATURE #111: GST INVOICE
    // ==================================================

    @Override
    @Transactional(readOnly = true)
    public DineInInvoiceResponse generateInvoice(
            Long orderId) {

        DineInOrder order =
                dineInOrderRepository.findById(orderId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Dine-in order not found with ID: "
                                        + orderId
                                )
                        );

        CustomerScope.requireOwner(
                order.getCustomerId()
        );

        List<DineInOrderItemResponse> itemResponses =
                mapItemResponses(order);

        return DineInInvoiceResponse.builder()

                .invoiceNumber(
                        "INV-" + order.getOrderNumber()
                )

                .restaurantName(
                        "Godavari's Kitchen - Authentic Andhra Fine Dining"
                )

                .gstin("29AABCG4829K1Z5")
                .sacCode("996331")

                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .customerId(order.getCustomerId())
                .reservationId(order.getReservationId())

                .tableNumber(
                        order.getTableNumber() != null
                                ? order.getTableNumber()
                                : "PRE-ORDER"
                )

                .orderStatus(order.getStatus())
                .paymentStatus(order.getPaymentStatus())

                .paymentMethod(
                        order.getPaymentMethod() != null
                                ? order.getPaymentMethod()
                                : "PENDING"
                )

                .lineItems(itemResponses)

                .subtotalAmount(order.getSubtotalAmount())

                .cgstRate("2.5%")
                .cgstAmount(order.getCgstAmount())

                .sgstRate("2.5%")
                .sgstAmount(order.getSgstAmount())

                .grandTotalAmount(
                        order.getGrandTotalAmount()
                )

                .advancePaidAmount(
                        order.getAdvancePaidAmount()
                )

                .remainingBalanceAmount(
                        order.getRemainingBalanceAmount()
                )

                .invoiceGeneratedAt(
                        LocalDateTime.now()
                )

                .build();
    }

    // ==================================================
    // FEATURE #112: DINING FEEDBACK
    // ==================================================

    @Override
    public DineInOrderResponse submitDiningFeedback(
            Long orderId,
            DiningFeedbackRequest request) {

        DineInOrder order =
                dineInOrderRepository.findById(orderId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Dine-in order not found with ID: "
                                        + orderId
                                )
                        );

        CustomerScope.requireOwner(
                order.getCustomerId()
        );

        if (order.getStatus()
                == DineInOrderStatus.CANCELLED) {

            throw new IllegalStateException(
                    "Cannot submit feedback for a cancelled order."
            );
        }

        if (order.getStatus() != DineInOrderStatus.SERVED

                && order.getStatus()
                        != DineInOrderStatus.COMPLETED) {

            throw new IllegalStateException(
                    "Feedback can be submitted only "
                    + "after food is served."
            );
        }

        order.setFoodRating(
                request.getFoodRating()
        );

        order.setServiceRating(
                request.getServiceRating()
        );

        order.setFeedbackComment(
                request.getFeedbackComment()
        );

        order.setUpdatedAt(
                LocalDateTime.now()
        );

        DineInOrder saved =
                dineInOrderRepository.save(order);

        dineInOrderRepository.flush();

        DineInOrderResponse response =
                mapToResponse(saved);

        response.setStatusMessage(
                "Thank you for rating Godavari's Kitchen! "
                + "Food: "
                + request.getFoodRating()
                + "/5, Service: "
                + request.getServiceRating()
                + "/5."
        );

        return response;
    }

    // ==================================================
    // FEATURE #113: CUSTOMER DINING HISTORY
    // ==================================================

    @Override
    @Transactional(readOnly = true)
    public List<DineInOrderResponse> getCustomerDiningHistory(
            Long customerId) {

        CustomerScope.requireOwner(customerId);

        return dineInOrderRepository

                .findByCustomerIdOrderByCreatedAtDesc(
                        customerId
                )

                .stream()

                .map(order -> {

                    DineInOrderResponse response =
                            mapToResponse(order);

                    response.setStatusMessage(
                            "Dine-in order "
                            + order.getOrderNumber()
                            + " ("
                            + order.getStatus()
                            + ")"
                    );

                    return response;
                })

                .toList();
    }

    // ==================================================
    // FEATURE #114: REORDER
    // ==================================================

    @Override
    public DineInOrderResponse reorderDineInOrder(
            Long orderId,
            DineInReorderRequest request) {

        DineInOrder previousOrder =
                dineInOrderRepository.findById(orderId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Previous dine-in order not found with ID: "
                                        + orderId
                                )
                        );

        CustomerScope.requireOwner(
                previousOrder.getCustomerId()
        );

        if (previousOrder.getItems() == null
                || previousOrder.getItems().isEmpty()) {

            throw new IllegalStateException(
                    "Cannot reorder from an order with no items."
            );
        }

        List<DineInOrderItemRequest> clonedItems =
                previousOrder.getItems()

                        .stream()

                        .map(item ->
                                DineInOrderItemRequest.builder()

                                        .menuItemId(
                                                item.getMenuItemId()
                                        )

                                        .quantity(
                                                item.getQuantity()
                                        )

                                        .customizationNote(
                                                item.getCustomizationNote()
                                        )

                                        .build()
                        )

                        .toList();

        Long effectiveCustomerId =
                request.getCustomerId() != null
                        ? request.getCustomerId()
                        : previousOrder.getCustomerId();

        String effectiveInstructions =
                request.getSpecialInstructions() != null
                        ? request.getSpecialInstructions()
                        : previousOrder.getSpecialInstructions();

        DineInOrderCreateRequest createRequest =
                DineInOrderCreateRequest.builder()

                        .tableId(request.getTableId())

                        .reservationId(
                                request.getReservationId()
                        )

                        .customerId(effectiveCustomerId)

                        .items(clonedItems)

                        .specialInstructions(
                                effectiveInstructions
                        )

                        .build();

        DineInOrderResponse response =
                createDineInOrder(createRequest);

        response.setStatusMessage(
                "Reorder placed successfully from "
                + previousOrder.getOrderNumber()
                + " at Table "
                + response.getTableNumber()
                + "."
        );

        return response;
    }

    // ==================================================
    // FEATURE #115: CONSOLIDATED TABLE BILLING
    // ==================================================

    @Override
    @Transactional(readOnly = true)
    public TableBillResponse getTableBill(Long tableId) {

        RestaurantTable table =
                restaurantTableRepository.findById(tableId)

                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Restaurant table not found with ID: "
                                        + tableId
                                )
                        );

        List<DineInOrder> activeTableOrders =
                dineInOrderRepository

                        .findByTableIdAndStatusNotInOrderByCreatedAtAsc(
                                tableId,
                                List.of(
                                        DineInOrderStatus.CANCELLED
                                )
                        )

                        .stream()

                        // Include orders belonging to the
                        // current dining session.

                        .filter(order ->
                                belongsToCurrentTableVisit(
                                        order,
                                        tableId
                                )
                        )

                        .toList();

        // Customers must only see their own orders.

        if (CustomerScope.isCustomer()) {

            activeTableOrders = activeTableOrders

                    .stream()

                    .filter(order -> {

                        try {

                            CustomerScope.requireOwner(
                                    order.getCustomerId()
                            );

                            return true;

                        } catch (AccessDeniedException ex) {

                            return false;
                        }
                    })

                    .toList();
        }

        BigDecimal totalSubtotal = BigDecimal.ZERO;
        BigDecimal totalCgst = BigDecimal.ZERO;
        BigDecimal totalSgst = BigDecimal.ZERO;
        BigDecimal totalGrand = BigDecimal.ZERO;
        BigDecimal totalAdvance = BigDecimal.ZERO;
        BigDecimal totalNetPayable = BigDecimal.ZERO;

        int totalItemsCount = 0;

        for (DineInOrder order : activeTableOrders) {

            totalSubtotal = totalSubtotal.add(
                    order.getSubtotalAmount()
            );

            totalCgst = totalCgst.add(
                    order.getCgstAmount()
            );

            totalSgst = totalSgst.add(
                    order.getSgstAmount()
            );

            totalGrand = totalGrand.add(
                    order.getGrandTotalAmount()
            );

            totalAdvance = totalAdvance.add(
                    order.getAdvancePaidAmount()
            );

            totalNetPayable = totalNetPayable.add(
                    order.getRemainingBalanceAmount()
            );

            totalItemsCount += order.getItems()
                    .stream()
                    .mapToInt(DineInOrderItem::getQuantity)
                    .sum();
        }

        List<DineInOrderResponse> orderResponses =
                activeTableOrders

                        .stream()
                        .map(this::mapToResponse)
                        .toList();

        return TableBillResponse.builder()

                .tableId(table.getId())
                .tableNumber(table.getTableNumber())
                .tableType(table.getTableType().name())

                .totalOrdersCount(
                        activeTableOrders.size()
                )

                .totalItemsCount(totalItemsCount)

                .consolidatedSubtotal(
                        totalSubtotal.setScale(
                                2,
                                RoundingMode.HALF_UP
                        )
                )

                .consolidatedCgst(
                        totalCgst.setScale(
                                2,
                                RoundingMode.HALF_UP
                        )
                )

                .consolidatedSgst(
                        totalSgst.setScale(
                                2,
                                RoundingMode.HALF_UP
                        )
                )

                .consolidatedGrandTotal(
                        totalGrand.setScale(
                                2,
                                RoundingMode.HALF_UP
                        )
                )

                .totalAdvancePaid(
                        totalAdvance.setScale(
                                2,
                                RoundingMode.HALF_UP
                        )
                )

                .netPayableBalance(
                        totalNetPayable.setScale(
                                2,
                                RoundingMode.HALF_UP
                        )
                )

                .orders(orderResponses)
                .generatedAt(LocalDateTime.now())

                .build();
    }

    // ==================================================
    // CHECK CURRENT DINING SESSION
    // ==================================================

    private boolean belongsToCurrentTableVisit(
            DineInOrder order,
            Long tableId) {

        // Walk-in orders without a reservation.

        if (order.getReservationId() == null) {

            return order.getStatus()
                    != DineInOrderStatus.COMPLETED;
        }

        return reserveTableRepository

                .findById(order.getReservationId())

                .filter(reservation ->
                        reservation.getStatus()
                                == ReservationStatus.CHECKED_IN
                )

                .filter(reservation ->
                        Objects.equals(
                                reservation.getTableId(),
                                tableId
                        )
                )

                .isPresent();
    }

    // ==================================================
    // CALCULATE FOOD PRICES AND GST
    // ==================================================

    private void populateItemsAndTaxes(
            DineInOrder order,
            List<DineInOrderItemRequest> itemRequests) {

        BigDecimal subtotal = BigDecimal.ZERO;

        int maxPrepMinutes = 15;

        for (DineInOrderItemRequest itemRequest
                : itemRequests) {

            Menu menu =
                    menuRepository
                            .findById(
                                    itemRequest.getMenuItemId()
                            )

                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Menu item not found with ID: "
                                            + itemRequest.getMenuItemId()
                                    )
                            );

            if (!MenuAvailability.orderable(
                    menu,
                    LocalDateTime.now()
            )) {

                throw new IllegalStateException(
                        "Menu item '"
                        + menu.getName()
                        + "' is currently unavailable or out of stock."
                );
            }

            // Always use saved database menu prices.

            BigDecimal unitPrice =
                    menu.getPrice()

                            .setScale(
                                    2,
                                    RoundingMode.HALF_UP
                            );

            BigDecimal lineTotal =
                    unitPrice.multiply(
                            BigDecimal.valueOf(
                                    itemRequest.getQuantity()
                            )
                    )

                    .setScale(
                            2,
                            RoundingMode.HALF_UP
                    );

            DineInOrderItem orderItem =
                    DineInOrderItem.builder()

                            .menuItemId(menu.getId())
                            .itemName(menu.getName())

                            .quantity(
                                    itemRequest.getQuantity()
                            )

                            .unitPrice(unitPrice)
                            .lineTotal(lineTotal)

                            .customizationNote(
                                    itemRequest.getCustomizationNote()
                            )

                            .build();

            order.addItem(orderItem);

            subtotal = subtotal.add(lineTotal);

            if (menu.getPreparationTime() != null

                    && menu.getPreparationTime()
                            > maxPrepMinutes) {

                maxPrepMinutes =
                        menu.getPreparationTime();
            }
        }

        subtotal = subtotal.setScale(
                2,
                RoundingMode.HALF_UP
        );

        BigDecimal cgst =
                subtotal.multiply(CGST_RATE)

                        .setScale(
                                2,
                                RoundingMode.HALF_UP
                        );

        BigDecimal sgst =
                subtotal.multiply(SGST_RATE)

                        .setScale(
                                2,
                                RoundingMode.HALF_UP
                        );

        BigDecimal grandTotal =
                subtotal.add(cgst)
                        .add(sgst)

                        .setScale(
                                2,
                                RoundingMode.HALF_UP
                        );

        order.setSubtotalAmount(subtotal);
        order.setCgstAmount(cgst);
        order.setSgstAmount(sgst);
        order.setGrandTotalAmount(grandTotal);

        order.setEstimatedPrepMinutes(
                maxPrepMinutes
        );
    }

    // ==================================================
    // VERIFY REQUIRED ADVANCE STATUS
    // ==================================================

    private boolean advanceSatisfied(DineInOrder order) {

        // Live table orders do not need advance payment.

        if (!Boolean.TRUE.equals(order.getPreOrder())) {

            return true;
        }

        BigDecimal required =
                order.getRequiredAdvanceAmount();

        if (required == null) {

            // Older food bookings without a required
            // advance snapshot require staff reconciliation.

            return false;
        }

        if (required.signum() == 0) {

            return true;
        }

        boolean verifiedPaymentStatus =

                order.getPaymentStatus()
                        == PaymentStatus.PAID

                || order.getPaymentStatus()
                        == PaymentStatus.PARTIALLY_PAID;

        return verifiedPaymentStatus

                && order.getAdvancePaidAmount()
                        .compareTo(required) >= 0;
    }

    // ==================================================
    // VALIDATE PAYMENT METHOD
    // ==================================================

    private String validateAndNormalizePaymentMethod(
            String method) {

        if (method == null || method.isBlank()) {

            throw new IllegalArgumentException(
                    "Payment method is required."
            );
        }

        String normalized =
                method.trim()
                        .toUpperCase(Locale.ROOT);

        if (!VALID_PAYMENT_METHODS.contains(normalized)) {

            throw new IllegalArgumentException(
                    "Invalid payment method. "
                    + "Allowed values: UPI, CARD, CASH."
            );
        }

        return normalized;
    }

    // ==================================================
    // GENERATE UNIQUE ORDER NUMBER
    // ==================================================

    private String generateOrderNumber(String prefix) {

        String datePart =
                LocalDateTime.now()

                        .format(
                                DateTimeFormatter.ofPattern(
                                        "yyyyMMdd"
                                )
                        );

        String suffix =
                UUID.randomUUID()

                        .toString()
                        .substring(0, 5)
                        .toUpperCase(Locale.ROOT);

        return "GK-"
                + prefix
                + "-"
                + datePart
                + "-"
                + suffix;
    }

    // ==================================================
    // MAP ORDER ITEMS
    // ==================================================

    private List<DineInOrderItemResponse> mapItemResponses(
            DineInOrder order) {

        return order.getItems()

                .stream()

                .map(item ->
                        DineInOrderItemResponse.builder()

                                .id(item.getId())
                                .menuItemId(item.getMenuItemId())
                                .itemName(item.getItemName())
                                .quantity(item.getQuantity())
                                .unitPrice(item.getUnitPrice())
                                .lineTotal(item.getLineTotal())

                                .customizationNote(
                                        item.getCustomizationNote()
                                )

                                .build()
                )

                .toList();
    }

    // ==================================================
    // MAP DINE-IN ORDER RESPONSE
    // ==================================================

    private DineInOrderResponse mapToResponse(
            DineInOrder order) {

        return DineInOrderResponse.builder()

                .id(order.getId())
                .orderNumber(order.getOrderNumber())

                .customerId(order.getCustomerId())
                .reservationId(order.getReservationId())

                .tableId(order.getTableId())
                .tableNumber(order.getTableNumber())

                .preOrder(order.getPreOrder())
                .status(order.getStatus())
                .paymentStatus(order.getPaymentStatus())

                .subtotalAmount(order.getSubtotalAmount())
                .cgstAmount(order.getCgstAmount())
                .sgstAmount(order.getSgstAmount())
                .grandTotalAmount(order.getGrandTotalAmount())

                .requiredAdvanceAmount(
                        order.getRequiredAdvanceAmount()
                )

                .advancePaidAmount(
                        order.getAdvancePaidAmount()
                )

                .remainingBalanceAmount(
                        order.getRemainingBalanceAmount()
                )

                .paymentMethod(order.getPaymentMethod())

                .specialInstructions(
                        order.getSpecialInstructions()
                )

                .estimatedPrepMinutes(
                        order.getEstimatedPrepMinutes()
                )

                .foodRating(order.getFoodRating())
                .serviceRating(order.getServiceRating())
                .feedbackComment(order.getFeedbackComment())

                .readyAt(order.getReadyAt())
                .servedAt(order.getServedAt())

                .items(mapItemResponses(order))

                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())

                .build();
    }
}