package com.godavariskitchen.controller;

import com.godavariskitchen.entity.*;
import com.godavariskitchen.enums.*;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.util.CheckoutDeliveryGuard;
import com.godavariskitchen.util.CheckoutFulfillmentGuard;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@RestController
@RequestMapping("/api/customer/checkout-orders")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerCheckoutDeliveryController {

    @PersistenceContext
    private EntityManager em;

    public record DeliveryOtpResponse(
            Long orderId,
            String deliveryStatus,
            boolean otpAvailable,
            boolean otpVerified,
            String otp
    ) {}

    @GetMapping("/{orderId}/delivery-otp")
    @Transactional(readOnly = true)
    public ResponseEntity<DeliveryOtpResponse> getDeliveryOtp(
            @PathVariable Long orderId,
            Authentication authentication
    ) {

        if (authentication == null ||
                !(authentication.getPrincipal()
                        instanceof CustomUserDetails principal) ||
                principal.getUser() == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer authentication required."
            );
        }

        User customer = em.find(
                User.class,
                principal.getUser().getId()
        );

        if (customer == null ||
                customer.getRole() != Role.CUSTOMER ||
                !Boolean.TRUE.equals(customer.getActive()) ||
                Boolean.TRUE.equals(customer.getAccountLocked())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Customer account unavailable."
            );
        }

        Order order = em.find(Order.class, orderId);

        if (order == null ||
                order.getUser() == null ||
                !Objects.equals(
                        order.getUser().getId(),
                        customer.getId()
                )) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found."
            );
        }

        if (!CheckoutFulfillmentGuard.isAdvanceOrder(order)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Delivery OTP is unavailable for this order."
            );
        }

        var assignments = em.createQuery("""
                select a from DeliveryAssignment a
                where a.referenceOrderId = :orderId
                and a.kotNumber = :kot
                and a.status not in :excluded
                """, DeliveryAssignment.class)

                .setParameter("orderId", orderId)

                .setParameter(
                        "kot",
                        CheckoutDeliveryGuard.PREFIX + orderId
                )

                .setParameter(
                        "excluded",
                        java.util.List.of(
                                DeliveryAssignmentStatus.CANCELLED,
                                DeliveryAssignmentStatus.REJECTED
                        )
                )

                .getResultList();

        if (assignments.size() > 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Delivery assignment requires reconciliation."
            );
        }

        if (assignments.isEmpty()) {

            return response(new DeliveryOtpResponse(
                    orderId,
                    "NOT_ASSIGNED",
                    false,
                    false,
                    null
            ));
        }

        DeliveryAssignment assignment = assignments.get(0);

        boolean verified = Boolean.TRUE.equals(
                assignment.getOtpVerified()
        );

        boolean available =
                order.getStatus() == OrderStatus.OUT_FOR_DELIVERY
                && assignment.getStatus()
                    == DeliveryAssignmentStatus.NEAR_DESTINATION
                && !verified
                && assignment.getDeliveryOtp() != null
                && assignment.getDeliveryOtp().matches("\\d{4}");

        if (available &&
                !CheckoutFulfillmentGuard
                        .payment(em, order, false)
                        .advanceVerified()) {

            available = false;
        }

        return response(new DeliveryOtpResponse(
                orderId,
                assignment.getStatus().name(),
                available,
                verified,
                available ? assignment.getDeliveryOtp() : null
        ));
    }

    private ResponseEntity<DeliveryOtpResponse> response(
            DeliveryOtpResponse body
    ) {

        return ResponseEntity.ok()
                .header("Cache-Control", "no-store")
                .body(body);
    }
}