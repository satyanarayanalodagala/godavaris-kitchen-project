package com.godavariskitchen.controller;

import com.godavariskitchen.entity.*;
import com.godavariskitchen.enums.*;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.util.CheckoutDeliveryGuard;
import com.godavariskitchen.util.CheckoutFulfillmentGuard;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/checkout-orders/{orderId}/delivery")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCheckoutDeliveryController {
    @PersistenceContext private EntityManager em;
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final SecureRandom RANDOM = new SecureRandom();
    // Existing restaurant pickup configuration. No default customer coordinates.
    private static final double PICKUP_LAT = 16.9994, PICKUP_LNG = 81.7712;
    public record Partner(Long id, Long userId, String name, String code) {}
    public record Assignment(Long id, String code, String partnerName, String status, BigDecimal balanceDue) {}
    public record View(Assignment assignment, List<Partner> availablePartners, boolean assignable) {}
    public record AssignRequest(Long partnerId, Double dropLatitude, Double dropLongitude) {}

    private Order order(Long id, boolean lock) {
        Order o = lock ? em.find(Order.class, id, LockModeType.PESSIMISTIC_WRITE) : em.find(Order.class, id);
        if (o == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Checkout order not found.");
        if (!CheckoutFulfillmentGuard.isAdvanceOrder(o)) throw CheckoutDeliveryGuard.conflict("This is not an advance checkout.");
        return o;
    }
    private User admin(Authentication auth) {
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails p) || p.getUser() == null)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator account required.");
        User u = em.find(User.class, p.getUser().getId());
        if (u == null || u.getRole() != Role.ADMIN || !Boolean.TRUE.equals(u.getActive()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator account required.");
        return u;
    }
    private List<DeliveryAssignment> deliveries(Order o, boolean lock) {
        var q = em.createQuery("""
            select a from DeliveryAssignment a where a.kotNumber = :kot order by a.id desc
            """, DeliveryAssignment.class).setParameter("kot", CheckoutDeliveryGuard.PREFIX + o.getId());
        if (lock) q.setLockMode(LockModeType.PESSIMISTIC_WRITE);
        List<DeliveryAssignment> rows = q.getResultList();
        if (rows.stream().anyMatch(a -> !o.getId().equals(a.getReferenceOrderId())))
            throw CheckoutDeliveryGuard.conflict("Conflicting delivery reference.");
        return rows;
    }
    private boolean open(DeliveryAssignment a) {
        return a.getStatus() != DeliveryAssignmentStatus.REJECTED && a.getStatus() != DeliveryAssignmentStatus.CANCELLED;
    }
    private Assignment summary(DeliveryAssignment a) {
        return new Assignment(a.getId(), a.getDeliveryCode(), a.getDeliveryPartner().getFullName(),
                a.getStatus().name(), a.getCodAmountToCollect());
    }
    @GetMapping
    @Transactional(readOnly = true)
    public View view(@PathVariable Long orderId, Authentication auth) {
        admin(auth);
        Order o = order(orderId, false);
        List<DeliveryAssignment> rows = deliveries(o, false).stream().filter(this::open).toList();
        if (rows.size() > 1) throw CheckoutDeliveryGuard.conflict("Multiple checkout deliveries require reconciliation.");
        if (!rows.isEmpty()) return new View(summary(rows.get(0)), List.of(), false);
        boolean ready = o.getStatus() == OrderStatus.READY
                && CheckoutFulfillmentGuard.payment(em, o, false).advanceVerified();
        if (!ready) return new View(null, List.of(), false);
        CheckoutDeliveryGuard.requirePacked(em, o, false);
        List<Partner> partners = em.createQuery("select p from DeliveryPartner p where p.active = true and p.availableForOrders = true order by p.fullName", DeliveryPartner.class)
                .getResultList().stream().filter(p -> CheckoutDeliveryGuard.eligible(em, p))
                .map(p -> new Partner(p.getId(), p.getUserId(), p.getFullName(), p.getPartnerCode())).toList();
        return new View(null, partners, true);
    }
    @PostMapping
    @Transactional
    @ResponseStatus(HttpStatus.CREATED)
    public Assignment assign(@PathVariable Long orderId, @RequestBody AssignRequest req, Authentication auth) {
        User admin = admin(auth);
        if (req == null || req.partnerId() == null || !validCoordinate(req.dropLatitude(), 90)
                || !validCoordinate(req.dropLongitude(), 180))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a partner and enter a confirmed delivery pin.");
        Order o = order(orderId, true);
        if (o.getStatus() != OrderStatus.READY) throw CheckoutDeliveryGuard.conflict("Checkout must be READY.");
        KitchenTicket k = CheckoutDeliveryGuard.requirePacked(em, o);
        var payment = CheckoutFulfillmentGuard.payment(em, o, true);
        if (!payment.advanceVerified()) throw CheckoutDeliveryGuard.conflict("Advance verification is required.");
        DeliveryPartner partner = em.find(DeliveryPartner.class, req.partnerId(), LockModeType.PESSIMISTIC_WRITE);
        if (!CheckoutDeliveryGuard.eligible(em, partner)) throw CheckoutDeliveryGuard.conflict("Partner is no longer available.");
        if (deliveries(o, true).stream().anyMatch(this::open)) throw CheckoutDeliveryGuard.conflict("This checkout is already assigned.");
        if (o.getDeliveryAddress() == null || o.getDeliveryAddress().isBlank() || o.getDeliveryAddress().length() > 350
                || o.getContactPhone() == null || o.getContactPhone().isBlank()
                || k.getOrderItemsSummary().length() > 500 || partner.getPerDeliveryBasePay() == null)
            throw CheckoutDeliveryGuard.conflict("Review customer address, contact, items or partner settings.");
        LocalDateTime now = LocalDateTime.now(IST);
        double km = distance(req.dropLatitude(), req.dropLongitude());
        int eta = Math.max(12, (int)Math.round(km * 5 + 8));
        String code = "DLV-GK-" + now.toLocalDate().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT);
        String otp = String.format(Locale.ROOT, "%04d", RANDOM.nextInt(9000) + 1000);
        DeliveryAssignment a = DeliveryAssignment.builder()
                .deliveryCode(code).deliveryPartner(partner).referenceOrderId(o.getId()).kotNumber(k.getKotNumber())
                .customerName(k.getCustomerName()).customerPhone(o.getContactPhone())
                .orderItemsSummary(k.getOrderItemsSummary()).orderAmount(o.getTotalAmount())
                .cashOnDelivery(true).codAmountToCollect(payment.balanceDue())
                .pickupLatitude(PICKUP_LAT).pickupLongitude(PICKUP_LNG)
                .dropAddress(o.getDeliveryAddress()).dropLatitude(req.dropLatitude()).dropLongitude(req.dropLongitude())
                .googleMapsNavigationUrl(String.format(Locale.ROOT,
                  "https://www.google.com/maps/dir/?api=1&origin=%.6f,%.6f&destination=%.6f,%.6f&travelmode=driving",
                  PICKUP_LAT, PICKUP_LNG, req.dropLatitude(), req.dropLongitude()))
                .estimatedDistanceKm(km).estimatedArrivalMinutes(eta).estimatedDeliveryAt(now.plusMinutes(eta))
                .status(DeliveryAssignmentStatus.ASSIGNED).assignedAt(now)
                .deliveryNotes(o.getDeliveryInstructions()).deliveryOtp(otp).otpVerified(false)
                .deliveryFeeEarned(partner.getPerDeliveryBasePay()).build();
        em.persist(a);
        em.persist(DeliveryTrackingLog.builder().deliveryAssignment(a).status(DeliveryAssignmentStatus.ASSIGNED)
                .eventType("DELIVERY_ASSIGNED").description("Assigned verified checkout " + o.getOrderNumber()
                    + "; remaining COD ₹" + payment.balanceDue() + ".")
                .performedBy(admin.getFirstName() + " " + admin.getLastName()).eventTime(now).build());
        em.persist(AuditLog.builder().user(admin).action("ADMIN_CHECKOUT_STATUS_CHANGED").entityType("CHECKOUT_ORDER")
                .entityId(orderId.toString()).status("SUCCESS")
                .description("READY → READY | Delivery " + code + " assigned to " + partner.getFullName()
                    + "; remaining COD ₹" + payment.balanceDue() + ".").build());
        // READY stays until the partner starts transit. No change to payment or KOT.
        em.flush();
        return summary(a);
    }
    private static boolean validCoordinate(Double value, int limit) {
        return value != null && Double.isFinite(value) && Math.abs(value) <= limit;
    }
    private static double distance(double lat, double lng) {
        double deltaLat = Math.toRadians(lat - PICKUP_LAT), deltaLng = Math.toRadians(lng - PICKUP_LNG);
        double h = Math.pow(Math.sin(deltaLat/2),2) + Math.cos(Math.toRadians(PICKUP_LAT))
                * Math.cos(Math.toRadians(lat)) * Math.pow(Math.sin(deltaLng/2),2);
        return Math.round(6371.0 * 2 * Math.asin(Math.sqrt(Math.min(1, Math.max(0, h)))) * 100) / 100.0;
    }
}
