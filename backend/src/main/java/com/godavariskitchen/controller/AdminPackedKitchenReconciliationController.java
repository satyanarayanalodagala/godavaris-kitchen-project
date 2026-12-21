package com.godavariskitchen.controller;

import com.godavariskitchen.entity.AuditLog;
import com.godavariskitchen.entity.DeliveryAssignment;
import com.godavariskitchen.entity.KitchenTicket;
import com.godavariskitchen.entity.Order;
import com.godavariskitchen.entity.OrderItem;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.KitchenOrderStatus;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.Role;
import com.godavariskitchen.util.CheckoutFulfillmentGuard;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Explicit recovery of a PACKED checkout processed by the old kitchen service.
 * Does not create tickets, change payments, or dispatch. Remove after recovery. */
@RestController
@RequestMapping("/api/admin/checkout-orders")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPackedKitchenReconciliationController {
    private final EntityManager em;

    public AdminPackedKitchenReconciliationController(EntityManager em) {
        this.em = em;
    }

    public record ReconcileRequest(@NotNull OrderStatus expectedStatus) {}
    public record ReconcileResult(Long orderId, String orderNumber,
                                  OrderStatus orderStatus, String kotNumber,
                                  KitchenOrderStatus kitchenStatus) {}

    @PostMapping("/{id}/reconcile-packed-kitchen")
    @Transactional
    public ReconcileResult reconcile(@PathVariable Long id,
                                     @Valid @RequestBody ReconcileRequest request,
                                     Authentication authentication) {
        User admin = em.createQuery("""
                select u from com.godavariskitchen.entity.User u
                where lower(u.email)=:email and u.role=:role
                """, User.class)
                .setParameter("email", authentication.getName().toLowerCase(Locale.ROOT))
                .setParameter("role", Role.ADMIN)
                .setMaxResults(1).getResultList().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Administrator account unavailable."));

        // Same lock ordering as the normal kitchen workflow.
        Order order = em.find(Order.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (order == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found.");
        }
        if (!CheckoutFulfillmentGuard.isAdvanceOrder(order)
                || order.getStatus() != request.expectedStatus()
                || !repairableStatus(order.getStatus())) {
            throw conflict("Only a stale CONFIRMED or PREPARING advance checkout can be reconciled. Refresh details.");
        }
        List<KitchenTicket> tickets = em.createQuery("""
                select k from KitchenTicket k
                where k.orderType=:type and k.referenceOrderId=:id
                """, KitchenTicket.class)
                .setParameter("type", PaymentOrderType.CHECKOUT_ORDER)
                .setParameter("id", id)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();
        if (tickets.size() != 1) {
            throw conflict("Exactly one linked checkout kitchen ticket is required.");
        }
        KitchenTicket ticket = tickets.get(0);
        requirePackedEvidence(order, ticket);

        // Existing server-side captured-advance and refund checks.
        CheckoutFulfillmentGuard.requireVerifiedAdvance(em, order);

        // Legacy assignments lack an order-type discriminator. Conservatively
        // stop for a matching numeric reference or KOT, even on a collision.
        boolean hasAssignment = !em.createQuery("""
                select d from DeliveryAssignment d
                where d.referenceOrderId=:id or d.kotNumber=:kot
                """, DeliveryAssignment.class)
                .setParameter("id", id)
                .setParameter("kot", ticket.getKotNumber())
                .setMaxResults(1).getResultList().isEmpty();
        if (hasAssignment) {
            throw conflict("A delivery assignment already exists or shares this reference. Manual review is required.");
        }

        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.READY);
        em.persist(AuditLog.builder().user(admin)
                .action("ADMIN_CHECKOUT_STATUS_CHANGED").entityType("CHECKOUT_ORDER")
                .entityId(id.toString())
                .description(previous.name() + " → READY | Reconciled from verified PACKED kitchen ticket "
                        + ticket.getKotNumber() + "; payment and delivery unchanged.")
                .status("SUCCESS").build());
        em.flush();
        return new ReconcileResult(id, order.getOrderNumber(), order.getStatus(),
                ticket.getKotNumber(), ticket.getStatus());
    }

    static boolean repairableStatus(OrderStatus status) {
        return status == OrderStatus.CONFIRMED || status == OrderStatus.PREPARING;
    }

    static void requirePackedEvidence(Order order, KitchenTicket ticket) {
        if (order == null || order.getId() == null || ticket == null
                || ticket.getOrderType() != PaymentOrderType.CHECKOUT_ORDER
                || !Objects.equals(order.getId(), ticket.getReferenceOrderId())
                || !Objects.equals("KOT-CHECKOUT-" + order.getId(), ticket.getKotNumber())
                || ticket.getStatus() != KitchenOrderStatus.PACKED
                || ticket.getServedAt() != null || ticket.getCompletedAt() != null
                || (ticket.getTableNumber() != null && !ticket.getTableNumber().isBlank())) {
            throw conflict("The linked ticket is not an undelivered PACKED checkout.");
        }
        if (order.getItems() == null || order.getItems().isEmpty()
                || order.getItems().stream().anyMatch(i -> i == null
                    || i.getQuantity() == null || i.getQuantity() <= 0
                    || i.getItemName() == null || i.getItemName().isBlank())) {
            throw conflict("The checkout items are incomplete.");
        }
        // Compare item descriptions independently of database row ordering.
        List<String> expected = order.getItems().stream()
                .map(i -> i.getQuantity() + " × " + i.getItemName()).sorted().toList();
        List<String> actual = ticket.getOrderItemsSummary() == null ? List.of()
                : Arrays.stream(ticket.getOrderItemsSummary().split("; ", -1)).sorted().toList();
        long count = order.getItems().stream().mapToLong(OrderItem::getQuantity).sum();
        if (!expected.equals(actual)
                || ticket.getItemCount() == null || count != ticket.getItemCount()) {
            throw conflict("The packed ticket items do not match the checkout.");
        }
        if (!ordered(ticket.getCreatedAt(), ticket.getAcceptedAt(),
                ticket.getPreparingStartedAt(), ticket.getReadyAt(), ticket.getPackedAt())) {
            throw conflict("Kitchen lifecycle timestamps are missing or inconsistent.");
        }
        if (!hasEvent(ticket, KitchenOrderStatus.NEW, "ORDER_RECEIVED")
                || !hasEvent(ticket, KitchenOrderStatus.ACCEPTED, "ORDER_ACCEPTED")
                || !hasEvent(ticket, KitchenOrderStatus.PREPARING, "PREPARATION_STARTED")
                || !hasEvent(ticket, KitchenOrderStatus.READY, "ORDER_READY")
                || !hasEvent(ticket, KitchenOrderStatus.PACKED, "ORDER_PACKED")
                || ticket.getTimelineEvents().stream().anyMatch(event ->
                    event == null || event.getStatus() == KitchenOrderStatus.SERVED
                        || event.getStatus() == KitchenOrderStatus.CANCELLED)) {
            throw conflict("Kitchen timeline does not establish the complete packing workflow.");
        }
    }

    private static boolean ordered(LocalDateTime... values) {
        LocalDateTime previous = null;
        for (LocalDateTime value : values) {
            if (value == null || (previous != null && value.isBefore(previous))) return false;
            previous = value;
        }
        return true;
    }

    private static boolean hasEvent(KitchenTicket ticket, KitchenOrderStatus status, String type) {
        return ticket.getTimelineEvents() != null && ticket.getTimelineEvents().stream()
                .anyMatch(e -> e != null && e.getStatus() == status
                        && type.equals(e.getEventType()) && e.getEventTime() != null);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
