package com.godavariskitchen.util;

import com.godavariskitchen.entity.*;
import com.godavariskitchen.enums.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Shared guard for newly placed checkout orders using verified 50% advances.
 * Call mutation methods inside a transaction with the checkout row locked.
 * Dine-in and legacy COD order types are not handled by this class.
 */
public final class CheckoutFulfillmentGuard {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final Set<PaymentMode> ONLINE_MODES = EnumSet.of(
            PaymentMode.RAZORPAY_UPI, PaymentMode.RAZORPAY_CARD,
            PaymentMode.RAZORPAY_NETBANKING, PaymentMode.RAZORPAY_WALLET);
    private static final Set<KitchenOrderStatus> ACTIVE = EnumSet.of(
            KitchenOrderStatus.NEW, KitchenOrderStatus.ACCEPTED,
            KitchenOrderStatus.PREPARING, KitchenOrderStatus.READY,
            KitchenOrderStatus.PACKED);

    private CheckoutFulfillmentGuard() {}

    public record PaymentView(BigDecimal requiredAdvanceAmount,
                              BigDecimal amountPaid,
                              BigDecimal balanceDue,
                              String paymentStatus,
                              boolean advanceVerified,
                              Long transactionId,
                              boolean transactionExists) {}

    public static boolean isAdvanceOrder(Order order) {
        return order != null
                && order.getPaymentMethod() == PaymentMethod.RAZORPAY_ADVANCE_COD;
    }

    public static boolean isCheckoutTicket(KitchenTicket ticket) {
        return ticket.getOrderType() == PaymentOrderType.CHECKOUT_ORDER;
    }

    private static boolean same(BigDecimal a, BigDecimal b) {
        return a != null && b != null && a.compareTo(b) == 0;
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    public static PaymentView payment(EntityManager em, Order order, boolean lock) {
        BigDecimal total = order.getTotalAmount();
        BigDecimal advance = CheckoutAdvancePolicy.requiredAdvance(total);
        var query = em.createQuery("""
                select p from PaymentTransaction p
                where p.orderType = :type and p.referenceOrderId = :id
                order by p.id
                """, PaymentTransaction.class)
                .setParameter("type", PaymentOrderType.CHECKOUT_ORDER)
                .setParameter("id", order.getId());
        if (lock) query.setLockMode(LockModeType.PESSIMISTIC_WRITE);
        List<PaymentTransaction> rows = query.getResultList();
        if (rows.size() != 1) {
            return new PaymentView(advance, BigDecimal.ZERO, total,
                    rows.isEmpty() ? "UNPAID" : "RECONCILIATION_REQUIRED",
                    false, null, !rows.isEmpty());
        }

        PaymentTransaction tx = rows.get(0);
        boolean verified = verifiesAdvance(order, tx) || verifiesSettled(order, tx);
        // Display amounts from a single ledger, but never authorize from them alone.
        return new PaymentView(advance, tx.getAmountPaid(), tx.getBalanceDue(),
                tx.getStatus() == null ? "UNKNOWN" : tx.getStatus().name(),
                verified, tx.getId(), true);
    }

    public static boolean verifiesAdvance(Order order, PaymentTransaction tx) {
        return verifiesLedger(order, tx, false);
    }

    public static boolean verifiesSettled(Order order, PaymentTransaction tx) {
        return verifiesLedger(order, tx, true);
    }

    private static boolean verifiesLedger(Order order, PaymentTransaction tx, boolean settled) {
        if (!isAdvanceOrder(order) || tx == null
                || tx.getOrderType() != PaymentOrderType.CHECKOUT_ORDER
                || !Objects.equals(order.getId(), tx.getReferenceOrderId())
                || !Objects.equals(order.getCustomerId(), tx.getCustomerId())
                || !Boolean.TRUE.equals(tx.getSignatureVerified())
                || !ONLINE_MODES.contains(tx.getPaymentMode())
                || !"INR".equals(tx.getCurrency())
                || order.getSubtotal() == null || order.getDiscountAmount() == null
                || order.getCgst() == null || order.getSgst() == null
                || order.getDeliveryCharge() == null || order.getTotalAmount() == null
                || order.getTotalAmount().signum() <= 0) {
            return false;
        }
        BigDecimal taxable = order.getSubtotal().subtract(order.getDiscountAmount()).max(BigDecimal.ZERO);
        BigDecimal total = order.getTotalAmount();
        BigDecimal advance = CheckoutAdvancePolicy.requiredAdvance(total);
        BigDecimal remaining = CheckoutAdvancePolicy.remainingBalance(total);
        if (remaining.signum() <= 0
                || !same(total, taxable.add(order.getCgst()).add(order.getSgst()).add(order.getDeliveryCharge()))
                || !same(taxable, tx.getTaxableAmount())
                || !same(order.getCgst(), tx.getCgstAmount())
                || !same(order.getSgst(), tx.getSgstAmount())
                || !same(total, tx.getTotalOrderAmount())
                || !same(BigDecimal.ZERO, tx.getTotalRefundedAmount())
                || tx.getRefunds() == null || !tx.getRefunds().isEmpty()
                || tx.getStatus() != (settled ? PaymentStatus.CAPTURED : PaymentStatus.PARTIALLY_PAID)
                || !same(settled ? total : advance, tx.getAmountPaid())
                || !same(settled ? BigDecimal.ZERO : remaining, tx.getBalanceDue())
                || tx.getAttempts() == null || tx.getAttempts().size() != 1) {
            return false;
        }
        if (settled && (tx.getInstallments() == null || tx.getInstallments().size() != 2
                || tx.getInstallments().stream().noneMatch(i -> i.getPaymentMode() == PaymentMode.CASH_ON_DELIVERY
                    && i.getStatus() == PaymentStatus.CAPTURED && same(remaining, i.getAmount())))) return false;
        PaymentAttempt attempt = tx.getAttempts().get(0);
        return attempt.getStatus() == PaymentStatus.CAPTURED
                && Boolean.TRUE.equals(attempt.getSignatureVerified())
                && ONLINE_MODES.contains(attempt.getPaymentMode())
                && present(attempt.getRazorpayOrderId())
                && present(attempt.getRazorpayPaymentId())
                && Objects.equals(attempt.getRazorpayOrderId(), tx.getRazorpayOrderId())
                && Objects.equals(attempt.getRazorpayPaymentId(), tx.getRazorpayPaymentId())
                && same(advance, attempt.getAmount());
    }

    public static void settleCash(EntityManager em, Order order, DeliveryAssignment assignment, LocalDateTime now) {
        var rows = em.createQuery("select p from PaymentTransaction p where p.orderType = :type and p.referenceOrderId = :id", PaymentTransaction.class)
                .setParameter("type", PaymentOrderType.CHECKOUT_ORDER).setParameter("id", order.getId())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        if (rows.size() != 1 || !verifiesAdvance(order, rows.get(0))) throw conflict("Verified unpaid balance required.");
        PaymentTransaction tx = rows.get(0);
        BigDecimal cash = tx.getBalanceDue();
        if (cash.signum() <= 0 || !same(cash, assignment.getCodAmountToCollect())
                || tx.getInstallments() == null || tx.getInstallments().size() != 1
                || !same(tx.getAmountPaid(), tx.getInstallments().get(0).getAmount())
                || tx.getInstallments().get(0).getStatus() != PaymentStatus.CAPTURED
                || !ONLINE_MODES.contains(tx.getInstallments().get(0).getPaymentMode())) {
            throw conflict("Payment installments require reconciliation.");
        }
        tx.addInstallment(PaymentInstallment.builder().installmentNumber(2).amount(cash)
                .paymentMode(PaymentMode.CASH_ON_DELIVERY).status(PaymentStatus.CAPTURED)
                .note("Cash collected at verified delivery handover: " + assignment.getDeliveryCode())
                .paidAt(now).build());
        tx.setAmountPaid(tx.getTotalOrderAmount());
        tx.setBalanceDue(BigDecimal.ZERO.setScale(2));
        tx.setStatus(PaymentStatus.CAPTURED);
        tx.setPaidAt(now);
        assignment.setCodAmountToCollect(BigDecimal.ZERO.setScale(2));
    }

    public static void requireVerifiedAdvance(EntityManager em, Order order) {
        if (!payment(em, order, true).advanceVerified()) {
            throw conflict("The verified 50% advance is required before kitchen fulfillment.");
        }
    }

    public static void createKitchenTicket(EntityManager em, Order order, String customerName, String actor) {
        requireVerifiedAdvance(em, order);
        // This checkout ID is the unique business reference; other legacy IDs may overlap.
        String kotNumber = "KOT-CHECKOUT-" + order.getId();
        List<KitchenTicket> existing = em.createQuery("""
                select k from KitchenTicket k
                where k.orderType = :type and k.referenceOrderId = :id
                """, KitchenTicket.class)
                .setParameter("type", PaymentOrderType.CHECKOUT_ORDER)
                .setParameter("id", order.getId())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        if (!existing.isEmpty()) {
            throw conflict("A kitchen ticket already exists. Reconcile the checkout before confirmation.");
        }
        KitchenQueueConfig config = em.find(KitchenQueueConfig.class, 1L, LockModeType.PESSIMISTIC_WRITE);
        if (config == null) {
            throw conflict("Open Kitchen Management once to initialize the kitchen queue, then retry confirmation.");
        }
        if (!Boolean.TRUE.equals(config.getAcceptingNewOrders())) {
            throw conflict("The kitchen is paused. Retry confirmation when it accepts orders.");
        }
        long activeCount = em.createQuery("""
                select count(k) from KitchenTicket k where k.status in :statuses
                """, Long.class).setParameter("statuses", ACTIVE).getSingleResult();
        if (config.getMaxConcurrentOrders() == null || activeCount >= config.getMaxConcurrentOrders()) {
            throw conflict("The kitchen queue is full. Retry confirmation when space is available.");
        }
        if (order.getItems() == null || order.getItems().isEmpty()
                || order.getItems().stream().anyMatch(i -> i.getQuantity() == null
                    || i.getQuantity() <= 0 || !present(i.getItemName()))) {
            throw conflict("The ordered items are incomplete.");
        }
        String summary = order.getItems().stream()
                .map(i -> i.getQuantity() + " × " + i.getItemName())
                .collect(Collectors.joining("; "));
        int count = order.getItems().stream().mapToInt(OrderItem::getQuantity).sum();
        int prep = config.getDefaultPrepMinutes() == null || config.getDefaultPrepMinutes() <= 0
                ? 20 : config.getDefaultPrepMinutes();
        LocalDateTime now = LocalDateTime.now(IST);

        KitchenTicket ticket = KitchenTicket.builder()
                .kotNumber(kotNumber)
                .referenceOrderId(order.getId())
                .orderType(PaymentOrderType.CHECKOUT_ORDER)
                .customerName(customerName)
                .customerPhone(order.getContactPhone())
                .orderItemsSummary(summary)
                .itemCount(count)
                .kitchenNotes(order.getCookingInstructions())
                .status(KitchenOrderStatus.NEW)
                .priority(KitchenPriority.NORMAL)
                .station(KitchenStation.MAIN_KITCHEN)
                .queuePosition(Math.toIntExact(activeCount + 1))
                .estimatedPrepMinutes(prep)
                .estimatedCompletionAt(now.plusMinutes(prep))
                .slaBreached(false)
                .build();
        ticket.getTimelineEvents().add(KitchenOrderTimeline.builder()
                .kitchenTicket(ticket)
                .status(KitchenOrderStatus.NEW)
                .eventType("ORDER_RECEIVED")
                .description("Verified advance; checkout " + order.getOrderNumber() + " confirmed and queued.")
                .performedBy(actor)
                .eventTime(now)
                .build());
        em.persist(ticket);
    }

    /**
     * Acquires the checkout order lock first, then refreshes/locks the ticket.
     * Returns null for every legacy kitchen ticket.
     */
    public static Order lockForKitchenAction(EntityManager em, KitchenTicket ticket) {
        if (!isCheckoutTicket(ticket)) return null;
        Order order = em.find(Order.class, ticket.getReferenceOrderId(), LockModeType.PESSIMISTIC_WRITE);
        if (!isAdvanceOrder(order)) throw conflict("Checkout reference is invalid.");
        em.refresh(ticket, LockModeType.PESSIMISTIC_WRITE);
        if (!isCheckoutTicket(ticket) || !Objects.equals(ticket.getReferenceOrderId(), order.getId())
                || !Objects.equals(ticket.getKotNumber(), "KOT-CHECKOUT-" + order.getId())) {
            throw conflict("Checkout kitchen ticket requires reconciliation.");
        }
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.DELIVERED) {
            throw conflict("This checkout order is closed.");
        }
        return order;
    }

    public static Order requireKitchenStage(EntityManager em, KitchenTicket ticket, OrderStatus expected) {
        Order order = lockForKitchenAction(em, ticket);
        if (order == null) return null;
        if (order.getStatus() != expected) {
            throw conflict("Refresh the checkout order and kitchen ticket. Their statuses must agree.");
        }
        requireVerifiedAdvance(em, order);
        return order;
    }
}
