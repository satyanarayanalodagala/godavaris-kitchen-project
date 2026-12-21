package com.godavariskitchen.controller;

import com.godavariskitchen.entity.AuditLog;
import com.godavariskitchen.entity.Order;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.enums.PaymentMethod;
import com.godavariskitchen.enums.Role;
import com.godavariskitchen.util.CheckoutFulfillmentGuard;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/admin/checkout-orders")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCheckoutOrderController {

    private final EntityManager em;
    private static final String ENTITY = " from com.godavariskitchen.entity.Order o left join o.user u on u.id = o.customerId ";
    private static final String FIELDS = """
            select o.id, o.orderNumber, o.customerId, u.email, u.firstName, u.lastName,
                   o.orderDate, o.status, o.paymentMethod, o.totalAmount
            """;
    private static final List<OrderStatus> IN_PROGRESS_STATUSES = List.of(
        OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY);
    private static final String AUDIT_TYPE = "CHECKOUT_ORDER";
    private static final String AUDIT_ACTION = "ADMIN_CHECKOUT_STATUS_CHANGED";

    public AdminCheckoutOrderController(EntityManager em) { this.em = em; }

    public record OrderRow(Long id, String number, Long customerId, String customer,
                           boolean profileAvailable, LocalDateTime date, OrderStatus status,
                           PaymentMethod paymentMethod, BigDecimal total) {}
    public record OrderPage(List<OrderRow> rows, Map<String,Long> statusCounts,
                            long total, int page, int size, long pages) {}
    public record Item(Long id, String name, String image, Integer quantity,
                       BigDecimal unitPrice, BigDecimal total) {}
    public record History(LocalDateTime date, String actor, String description) {}
    public record Detail(OrderRow order, String email, String phone, String address,
                         String cookingInstructions, String deliveryInstructions,
                         BigDecimal subtotal, String couponCode, BigDecimal discount,
                         BigDecimal cgst, BigDecimal sgst, BigDecimal tax,
                         BigDecimal deliveryCharge, List<Item> items,
                         List<History> history, List<OrderStatus> allowedStatuses,
                         String paymentNotice, String workflowNotice,
                         CheckoutFulfillmentGuard.PaymentView checkoutPayment) {}
    public record UpdateStatus(@NotNull OrderStatus expectedStatus,
                               @NotNull OrderStatus status,
                               @Size(max=300) String reason) {}

    @GetMapping
    @Transactional(readOnly = true)
    public OrderPage list(
        @RequestParam(defaultValue="") String search,
        @RequestParam(required=false) String status,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue="0") int page,
        @RequestParam(defaultValue="15") int size,
        @RequestParam(defaultValue="newest") String sort) {

        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE)
            throw bad("Invalid page or page size.");
        if (search.length() > 120) throw bad("Search is limited to 120 characters.");
        if (startDate != null && endDate != null && startDate.isAfter(endDate))
            throw bad("Start date must not be after end date.");
        if (endDate != null && endDate.getYear() > 9998) throw bad("Invalid end date.");

        List<OrderStatus> selected = filterStatuses(status);

        String orderBy = switch (sort) {
            case "newest" -> " order by o.orderDate desc, o.id desc";
            case "oldest" -> " order by o.orderDate asc, o.id asc";
            case "amount-high" -> " order by o.totalAmount desc, o.id desc";
            case "amount-low" -> " order by o.totalAmount asc, o.id desc";
            default -> throw bad("Invalid sort option.");
        };

        StringBuilder where = new StringBuilder(" where 1=1");
        Map<String,Object> params = new LinkedHashMap<>();
        if (!search.isBlank()) {
            where.append("""
                 and (lower(o.orderNumber) like :q escape '!'
                 or lower(concat(concat(coalesce(u.firstName,''),' '),coalesce(u.lastName,''))) like :q escape '!')
                """);
            String escaped = search.trim().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%","!%").replace("_","!_");
            params.put("q", "%" + escaped + "%");
        }
        if (startDate != null) {
            where.append(" and o.orderDate >= :start");
            params.put("start", startDate.atStartOfDay());
        }
        if (endDate != null) {
            where.append(" and o.orderDate < :end");
            params.put("end", endDate.plusDays(1).atStartOfDay());
        }

        Map<String,Long> counts = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) counts.put(s.name(),0L);
        var grouped = bind(em.createQuery("select o.status,count(o)" + ENTITY + where
            + " group by o.status", Object[].class), params);
        for (Object[] row : grouped.getResultList())
            counts.put(((OrderStatus)row[0]).name(), (Long) row[1]);

        long total = selected.isEmpty()
            ? counts.values().stream().mapToLong(Long::longValue).sum()
            : selected.stream().mapToLong(s -> counts.getOrDefault(s.name(), 0L)).sum();
        if (!selected.isEmpty()) {
            where.append(" and o.status in :selectedStatuses");
            params.put("selectedStatuses", selected);
        }
        long pages = total == 0 ? 0 : (total-1)/size+1;
        int actualPage = pages == 0 ? 0 : (int)Math.min(page,pages-1);
        List<OrderRow> rows = bind(em.createQuery(FIELDS + ENTITY + where + orderBy,Object[].class), params)
            .setFirstResult(actualPage*size).setMaxResults(size).getResultList().stream()
            .map(this::row).toList();
        return new OrderPage(rows,counts,total,actualPage,size,pages);
    }

    // Filter group is not an actual order lifecycle status.
    static List<OrderStatus> filterStatuses(String status) {
        if (status == null || status.isBlank()) return List.of();
        if ("IN_PROGRESS".equals(status)) return IN_PROGRESS_STATUSES;
        try {
            return List.of(OrderStatus.valueOf(status));
        } catch (IllegalArgumentException ex) {
            throw bad("Invalid order status filter.");
        }
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public Detail get(@PathVariable Long id) { return detail(id); }

    @PatchMapping("/{id}/status")
    @Transactional
    public Detail update(@PathVariable Long id, @Valid @RequestBody UpdateStatus request,
                         Authentication authentication) {
        // Lock only the checkout row; no payment or inventory state is changed.
        Order order = em.find(Order.class,id,LockModeType.PESSIMISTIC_WRITE);
        if (order == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found.");
        if (order.getStatus() != request.expectedStatus())
            throw conflict("Order status has changed. Refresh before trying again.");

        Detail before = detail(id);
        if (!before.allowedStatuses().contains(request.status()))
            throw conflict(before.workflowNotice().isBlank() ? "That status transition is not allowed." : before.workflowNotice());

        String reason = Objects.toString(request.reason(),"").trim();
        if (request.status() == OrderStatus.CANCELLED && reason.isBlank())
            throw bad("A cancellation reason is required.");

        User admin = em.createQuery("select u from com.godavariskitchen.entity.User u where lower(u.email)=:email and u.role=:role",User.class)
            .setParameter("email", authentication.getName().toLowerCase(Locale.ROOT))
            .setParameter("role",Role.ADMIN).setMaxResults(1).getResultList().stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,"Admin account unavailable."));
        if (CheckoutFulfillmentGuard.isAdvanceOrder(order)) {
            if (request.status() == OrderStatus.CONFIRMED) {
                // Same database transaction: if ticket creation fails, confirmation rolls back.
                CheckoutFulfillmentGuard.createKitchenTicket(em, order,
                        before.order().customer(), "ADMIN");
            } else if (request.status() == OrderStatus.CANCELLED
                    && CheckoutFulfillmentGuard.payment(em, order, true).transactionExists()) {
                throw conflict("This checkout has a payment transaction. Reconciliation is required.");
            }
        }
        order.setStatus(request.status());
        String description = request.expectedStatus().name() + " → " + request.status().name()
                + (reason.isBlank() ? "" : " | " + reason);
        em.persist(AuditLog.builder().user(admin).action(AUDIT_ACTION).entityType(AUDIT_TYPE)
            .entityId(id.toString()).description(description).status("SUCCESS").build());
        em.flush();
        return detail(id);
    }

    private Detail detail(Long id) {
        List<Object[]> rows = em.createQuery(FIELDS + """
            , u.email, o.contactPhone, o.deliveryAddress, o.cookingInstructions, o.deliveryInstructions,
              o.subtotal, o.couponCode, o.discountAmount, o.cgst, o.sgst, o.taxAmount, o.deliveryCharge
            """ + ENTITY + " where o.id=:id",Object[].class).setParameter("id",id).getResultList();
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found.");
        Object[] r = rows.get(0);
        OrderRow order = row(r);
        List<Item> items = em.createQuery("""
            select i.id,i.itemName,m.imageUrl,i.quantity,i.unitPrice,i.totalPrice
            from OrderItem i left join i.menu m where i.order.id=:id order by i.id
            """,Object[].class).setParameter("id",id).getResultList().stream()
            .map(i -> new Item((Long)i[0],(String)i[1],(String)i[2],(Integer)i[3],(BigDecimal)i[4],(BigDecimal)i[5])).toList();
        List<History> history = em.createQuery("""
            select a.createdAt,u.firstName,u.lastName,a.description
            from AuditLog a left join a.user u where a.entityType=:type and a.entityId=:id and a.action=:action
            order by a.createdAt desc,a.id desc
            """,Object[].class).setParameter("type",AUDIT_TYPE).setParameter("id",id.toString())
            .setParameter("action",AUDIT_ACTION).setMaxResults(100).getResultList().stream()
            .map(h -> new History((LocalDateTime)h[0],name(h[1],h[2],"Administrator (profile unavailable)"),(String)h[3])).toList();

        boolean cod = order.paymentMethod()==PaymentMethod.CASH_ON_DELIVERY;
        String paymentNotice = cod
            ? "Cash on delivery selected. Cash collection is not tracked or verified by this module."
            : "Online payment not verified for this checkout. Payment integration and reconciliation are required.";
        String workflowNotice = "";
        List<OrderStatus> allowed = List.of();
        CheckoutFulfillmentGuard.PaymentView checkoutPayment = null;
        if (order.paymentMethod() == PaymentMethod.RAZORPAY_ADVANCE_COD) {
            Order entity = em.find(Order.class, id);
            checkoutPayment = CheckoutFulfillmentGuard.payment(em, entity, false);
            paymentNotice = checkoutPayment.advanceVerified()
                ? "50% advance verified. Remaining balance is payable on delivery."
                : "Advance is not eligible for fulfillment. Review the payment status.";
            boolean completeDetails = order.profileAvailable()
                && !Objects.toString(r[12], "").isBlank()
                && !items.isEmpty()
                && items.stream().allMatch(i -> i.quantity() != null && i.quantity() > 0);
            if (order.status() == OrderStatus.PLACED) {
                if (checkoutPayment.advanceVerified() && completeDetails) {
                    allowed = List.of(OrderStatus.CONFIRMED);
                    workflowNotice = "Confirm this verified checkout to create its kitchen ticket.";
                } else if (!checkoutPayment.transactionExists()) {
                    allowed = List.of(OrderStatus.CANCELLED);
                    workflowNotice = "Waiting for the verified 50% advance.";
                } else {
                    workflowNotice = "Waiting for advance verification or staff reconciliation. Payment cancellation is not yet enabled.";
                }
            } else if (order.status()==OrderStatus.CONFIRMED || order.status()==OrderStatus.PREPARING) {
                workflowNotice = "Use Kitchen Management to prepare and mark the order ready.";
            } else if (order.status()==OrderStatus.READY || order.status()==OrderStatus.OUT_FOR_DELIVERY) {
                workflowNotice = "Use the linked kitchen ticket to pack the order. Delivery dispatch and cash settlement require the delivery integration.";
            } else {
                workflowNotice = "This order is closed.";
            }
        } else if (order.status()==OrderStatus.DELIVERED || order.status()==OrderStatus.CANCELLED) {
            workflowNotice = "This order is closed.";
        } else if (!cod) {
            workflowNotice = "Online fulfillment and cancellation are held until a verified checkout payment/refund workflow is connected.";
        } else if (!order.profileAvailable() || Objects.toString(r[12], "").isBlank()
                || items.isEmpty() || items.stream().anyMatch(i -> i.quantity() == null || i.quantity() <= 0)) {
            workflowNotice = "Order data is incomplete. Review the source record before fulfillment.";
            // Permit closing an incomplete, unfulfilled COD record; do not fabricate a customer.
            if (order.status()==OrderStatus.PLACED || order.status()==OrderStatus.CONFIRMED)
                allowed = List.of(OrderStatus.CANCELLED);
        } else {
            allowed = allowed(order.status());
        }
        return new Detail(order,(String)r[10],(String)r[11],(String)r[12],(String)r[13],(String)r[14],
            (BigDecimal)r[15],(String)r[16],(BigDecimal)r[17],(BigDecimal)r[18],(BigDecimal)r[19],
            (BigDecimal)r[20],(BigDecimal)r[21],items,history,allowed,paymentNotice,workflowNotice,checkoutPayment);
    }

    public static List<OrderStatus> allowed(OrderStatus status) {
        return switch (status) {
            case PLACED -> List.of(OrderStatus.CONFIRMED,OrderStatus.CANCELLED);
            case CONFIRMED -> List.of(OrderStatus.PREPARING,OrderStatus.CANCELLED);
            case PREPARING -> List.of(OrderStatus.READY);
            case READY -> List.of(OrderStatus.OUT_FOR_DELIVERY);
            case OUT_FOR_DELIVERY -> List.of(OrderStatus.DELIVERED);
            default -> List.of();
        };
    }

    private OrderRow row(Object[] r) {
        boolean validProfile = r[3]!=null;
        String customer = validProfile ? name(r[4],r[5],"Customer #"+r[2])
            : "Customer #"+r[2]+" (profile unavailable)";
        return new OrderRow((Long)r[0],(String)r[1],(Long)r[2],customer,validProfile,
            (LocalDateTime)r[6],(OrderStatus)r[7],(PaymentMethod)r[8],(BigDecimal)r[9]);
    }
    private static String name(Object first,Object last,String fallback) {
        String value = (Objects.toString(first,"")+" "+Objects.toString(last,"")).trim();
        return value.isBlank() ? fallback : value;
    }
    private static <T> TypedQuery<T> bind(TypedQuery<T> query,Map<String,Object> params) {
        params.forEach((k,v)->query.setParameter(k,v));
        return query;
    }
    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,message);
    }
    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT,message);
    }
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String,String>> handle(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
            .body(Map.of("message",Objects.toString(exception.getReason(),"Request failed.")));
    }
}
