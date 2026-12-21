package com.godavariskitchen.util;

import com.godavariskitchen.entity.*;
import com.godavariskitchen.enums.*;
import com.godavariskitchen.security.CustomUserDetails;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Isolates verified checkout deliveries from the existing standalone delivery workflow. */
public final class CheckoutDeliveryGuard {
    private CheckoutDeliveryGuard() {}
    public static final String PREFIX = "KOT-CHECKOUT-";
    public static final List<DeliveryAssignmentStatus> ACTIVE = List.of(
            DeliveryAssignmentStatus.ASSIGNED, DeliveryAssignmentStatus.ACCEPTED,
            DeliveryAssignmentStatus.PICKED_UP, DeliveryAssignmentStatus.IN_TRANSIT,
            DeliveryAssignmentStatus.NEAR_DESTINATION);

    public static boolean reserved(String kot) {
        return kot != null && kot.trim().toUpperCase(java.util.Locale.ROOT).startsWith(PREFIX);
    }
    public static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    public static KitchenTicket requirePacked(EntityManager em, Order order) {
        return requirePacked(em, order, true);
    }
    public static KitchenTicket requirePacked(EntityManager em, Order order, boolean lock) {
        if (!CheckoutFulfillmentGuard.isAdvanceOrder(order)) throw conflict("Not a verified-advance checkout.");
        var query = em.createQuery("""
            select k from KitchenTicket k where k.orderType = :type and k.referenceOrderId = :id
            """, KitchenTicket.class)
            .setParameter("type", PaymentOrderType.CHECKOUT_ORDER)
            .setParameter("id", order.getId());
        if (lock) query.setLockMode(LockModeType.PESSIMISTIC_WRITE);
        var tickets = query.getResultList();
        if (tickets.size() != 1) throw conflict("A unique linked kitchen ticket is required.");
        KitchenTicket ticket = tickets.get(0);
        String expected = order.getItems().stream()
            .map(i -> i.getQuantity() + " × " + i.getItemName()).collect(Collectors.joining("; "));
        if (!Objects.equals(ticket.getKotNumber(), PREFIX + order.getId())
            || ticket.getStatus() != KitchenOrderStatus.PACKED || ticket.getPackedAt() == null
            || order.getItems().isEmpty() || !Objects.equals(expected, ticket.getOrderItemsSummary())
            || !Objects.equals(ticket.getItemCount(), order.getItems().stream().mapToInt(OrderItem::getQuantity).sum())) {
            throw conflict("The linked kitchen ticket must be packed and match the checkout.");
        }
        return ticket;
    }

    public static boolean eligible(EntityManager em, DeliveryPartner p) {
        if (p == null || !Boolean.TRUE.equals(p.getActive())
            || !Boolean.TRUE.equals(p.getAvailableForOrders())
            || p.getDutyStatus() != DeliveryPartnerDutyStatus.ONLINE
            || p.getVehicleNumber() == null || p.getVehicleNumber().isBlank()
            || "NOT PROVIDED".equalsIgnoreCase(p.getVehicleNumber())
            || p.getUserId() == null) return false;
        User u = em.find(User.class, p.getUserId());
        if (u == null || u.getRole() != Role.DELIVERY_PARTNER
            || !Boolean.TRUE.equals(u.getActive()) || Boolean.TRUE.equals(u.getAccountLocked())
            || !u.getEmail().equalsIgnoreCase(p.getEmail())) return false;
        return em.createQuery("""
            select count(a) from DeliveryAssignment a
            where a.deliveryPartner.id = :id and a.status in :statuses
            """, Long.class).setParameter("id", p.getId()).setParameter("statuses", ACTIVE).getSingleResult() == 0L;
    }

    public static boolean validTransition(DeliveryAssignmentStatus current, DeliveryAssignmentStatus target) {
        return (current == DeliveryAssignmentStatus.ACCEPTED && target == DeliveryAssignmentStatus.PICKED_UP)
            || (current == DeliveryAssignmentStatus.PICKED_UP && target == DeliveryAssignmentStatus.IN_TRANSIT)
            || (current == DeliveryAssignmentStatus.IN_TRANSIT && target == DeliveryAssignmentStatus.NEAR_DESTINATION);
    }

    /** Caller runs in a transaction. Lock checkout -> ticket -> ledger -> partner -> assignment. */
    public static Order lockForRider(EntityManager em, DeliveryAssignment a) {
        if (!reserved(a.getKotNumber())) return null;
        Order order = em.find(Order.class, a.getReferenceOrderId(), LockModeType.PESSIMISTIC_WRITE);
        if (!CheckoutFulfillmentGuard.isAdvanceOrder(order)
            || !Objects.equals(a.getKotNumber(), PREFIX + order.getId())) {
            throw conflict("Invalid checkout delivery reference.");
        }
        requirePacked(em, order);
        var payment = CheckoutFulfillmentGuard.payment(em, order, true);
        if (!payment.advanceVerified()) throw conflict("Verified advance required.");
        DeliveryPartner partner = a.getDeliveryPartner();
        em.refresh(partner, LockModeType.PESSIMISTIC_WRITE);
        em.refresh(a, LockModeType.PESSIMISTIC_WRITE);
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails principal)
            || principal.getUser() == null
            || !Objects.equals(principal.getUser().getId(), partner.getUserId())
            || principal.getUser().getRole() != Role.DELIVERY_PARTNER
            || !Boolean.TRUE.equals(partner.getActive())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the assigned delivery partner may advance this checkout.");
        }
        User u = em.find(User.class, partner.getUserId());
        if (u == null || !Boolean.TRUE.equals(u.getActive()) || u.getRole() != Role.DELIVERY_PARTNER)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Delivery account inactive.");
        if (!Objects.equals(a.getKotNumber(), PREFIX + order.getId())
            || !Objects.equals(a.getReferenceOrderId(), order.getId())
            || !Boolean.TRUE.equals(a.getCashOnDelivery())
            || !same(a.getOrderAmount(), order.getTotalAmount())
            || !same(a.getCodAmountToCollect(), payment.balanceDue())) {
            throw conflict("Checkout delivery amounts require reconciliation.");
        }
        var expected = (a.getStatus() == DeliveryAssignmentStatus.IN_TRANSIT
                || a.getStatus() == DeliveryAssignmentStatus.NEAR_DESTINATION)
                ? OrderStatus.OUT_FOR_DELIVERY : OrderStatus.READY;
        if (order.getStatus() != expected || !ACTIVE.contains(a.getStatus()))
            throw conflict("Checkout and delivery statuses do not agree.");
        return order;
    }

    private static boolean same(BigDecimal a, BigDecimal b) {
        return a != null && b != null && a.compareTo(b) == 0;
    }
}
