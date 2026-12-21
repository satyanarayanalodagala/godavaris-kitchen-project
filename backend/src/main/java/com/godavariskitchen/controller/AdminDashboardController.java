package com.godavariskitchen.controller;

import com.godavariskitchen.enums.Role;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.enums.PaymentStatus;
import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import com.godavariskitchen.dto.request.RefreshTokenRequest;
import com.godavariskitchen.service.RefreshTokenService;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import java.lang.management.ManagementFactory;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/dashboard")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {
    private final EntityManager em;
    private final RefreshTokenService refreshTokens;
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final List<PaymentStatus> RECORDED = List.of(
        PaymentStatus.PAID, PaymentStatus.CAPTURED, PaymentStatus.PARTIALLY_PAID,
        PaymentStatus.REFUND_INITIATED, PaymentStatus.PARTIALLY_REFUNDED, PaymentStatus.REFUNDED);
    public AdminDashboardController(EntityManager em, RefreshTokenService refreshTokens) {
        this.em = em;
        this.refreshTokens = refreshTokens;
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request, Authentication auth) {
        try {
            var session = refreshTokens.validateRefreshToken(request.getRefreshToken());
            if (!session.getUser().getEmail().equalsIgnoreCase(auth.getName())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Session belongs to another user.");
            }
            refreshTokens.revokeSession(request.getRefreshToken());
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Refresh session is invalid or expired.");
        }
    }

    public record RevenuePoint(String date, BigDecimal amount) {}
    public record OrderRow(Long id, String number, String dish, String image, LocalDateTime date,
                           BigDecimal amount, String status, String customer) {}
    public record Dish(Long id, String name, String image, Long units) {}
    public record Snapshot(long customers, long orders, long reservations, BigDecimal revenue,
        BigDecimal testRevenue, List<RevenuePoint> revenuePoints, Map<String,Long> statuses,
        List<OrderRow> recentOrders, List<Dish> bestSellers, long pendingOrders,
        long pendingReservations, String asOf, long uptimeSeconds, int heapUsagePercent,
        long activeRefreshSessions) {}

    @GetMapping
    @Transactional(readOnly = true)
    public Snapshot dashboard(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        if (endDate.isBefore(startDate) || startDate.plusDays(365).isBefore(endDate)
            || endDate.isAfter(LocalDate.now(INDIA))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a valid date range of at most 366 days.");
        }
        LocalDateTime from = startDate.atStartOfDay(), to = endDate.plusDays(1).atStartOfDay();
        long customers = em.createQuery("select count(u) from com.godavariskitchen.entity.User u where u.role = :role", Long.class)
            .setParameter("role", Role.CUSTOMER).getSingleResult();
        Map<String,Long> statuses = new LinkedHashMap<>();
        for (OrderStatus status : OrderStatus.values()) statuses.put(status.name(), 0L);
        for (Object[] row : em.createQuery("select o.status, count(o) from com.godavariskitchen.entity.Order o where o.orderDate >= :from and o.orderDate < :to group by o.status", Object[].class)
            .setParameter("from", from).setParameter("to", to).getResultList()) {
            statuses.put(row[0].toString(), (Long) row[1]);
        }
        long orders = statuses.values().stream().mapToLong(Long::longValue).sum();
        long reservations = em.createQuery("select count(r) from Reservation r where r.reservationDate >= :from and r.reservationDate < :to", Long.class)
            .setParameter("from", from).setParameter("to", to).getSingleResult();
        // Recorded payments only, not order totals. Refund totals are attributed to the original payment date.
        Map<LocalDate,BigDecimal> daily = new TreeMap<>();
        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) daily.put(d, BigDecimal.ZERO);
        BigDecimal test = BigDecimal.ZERO;
        for (Object[] p : em.createQuery("""
            select p.paidAt, p.amountPaid, p.totalRefundedAmount, p.gatewayMode
            from PaymentTransaction p where p.paidAt >= :from and p.paidAt < :to
            and p.status in :statuses and p.currency = 'INR'
            and p.gatewayMode in ('LIVE_RAZORPAY', 'INTERNAL_LEDGER', 'TEST_RAZORPAY')
            """, Object[].class).setParameter("from", from).setParameter("to", to)
            .setParameter("statuses", RECORDED).getResultList()) {
            BigDecimal net = money(p[1]).subtract(money(p[2]));
            if ("TEST_RAZORPAY".equals(p[3])) test = test.add(net);
            else daily.merge(((LocalDateTime)p[0]).toLocalDate(), net, BigDecimal::add);
        }
        List<RevenuePoint> points = daily.entrySet().stream().map(e -> new RevenuePoint(e.getKey().toString(), e.getValue())).toList();
        BigDecimal revenue = daily.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        List<OrderRow> recent = new ArrayList<>();
        for (Object[] o : em.createQuery("""
            select o.id, o.orderNumber, o.orderDate, o.totalAmount, o.status, u.firstName, u.lastName, o.customerId
            from com.godavariskitchen.entity.Order o left join o.user u where o.orderDate >= :from and o.orderDate < :to
            order by o.orderDate desc, o.id desc
            """, Object[].class).setParameter("from", from).setParameter("to", to).setMaxResults(5).getResultList()) {
            List<Object[]> items = em.createQuery("""
                select i.itemName, m.imageUrl from OrderItem i left join i.menu m
                where i.order.id = :id order by i.id
                """, Object[].class).setParameter("id", o[0]).setMaxResults(1).getResultList();
            // Preserve checkout orders even when an older record has no joined user or menu.
            String customerName = (Objects.toString(o[5], "") + " " + Objects.toString(o[6], "")).trim();
            if (customerName.isBlank()) customerName = "Customer #" + Objects.toString(o[7], "unknown") + " (profile unavailable)";
            recent.add(new OrderRow((Long)o[0], (String)o[1], items.isEmpty() ? "Order" : (String)items.get(0)[0],
                items.isEmpty() ? null : (String)items.get(0)[1], (LocalDateTime)o[2], money(o[3]),
                o[4].toString(), customerName));
        }
        List<Dish> best = em.createQuery("""
            select m.id, m.name, m.imageUrl, sum(i.quantity)
            from OrderItem i join i.menu m join i.order o
            where o.orderDate >= :from and o.orderDate < :to and o.status = :delivered
            group by m.id, m.name, m.imageUrl order by sum(i.quantity) desc, m.id
            """, Object[].class).setParameter("from", from).setParameter("to", to)
            .setParameter("delivered", OrderStatus.DELIVERED).setMaxResults(5).getResultList()
            .stream().map(r -> new Dish((Long)r[0], (String)r[1], (String)r[2], (Long)r[3])).toList();
        long pendingOrders = em.createQuery("select count(o) from com.godavariskitchen.entity.Order o where o.status = :s", Long.class)
            .setParameter("s", OrderStatus.PLACED).getSingleResult();
        long pendingReservations = em.createQuery("select count(r) from Reservation r where r.status = :s and r.reservationDate >= :now", Long.class)
            .setParameter("s", ReservationStatus.PENDING).setParameter("now", LocalDateTime.now(INDIA)).getSingleResult();
        long sessions = em.createQuery("select count(s) from UserSession s where s.revoked = false and s.expiresAt > :now", Long.class)
            .setParameter("now", LocalDateTime.now()).getSingleResult();
        var heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        int heapPct = heap.getMax() > 0 ? (int)Math.round(100.0 * heap.getUsed() / heap.getMax()) : -1;
        return new Snapshot(customers, orders, reservations, revenue, test, points, statuses, recent, best,
            pendingOrders, pendingReservations, OffsetDateTime.now(INDIA).toString(),
            ManagementFactory.getRuntimeMXBean().getUptime()/1000, heapPct, sessions);
    }

    private static BigDecimal money(Object value) {
        return value == null ? BigDecimal.ZERO : (BigDecimal)value;
    }
}
