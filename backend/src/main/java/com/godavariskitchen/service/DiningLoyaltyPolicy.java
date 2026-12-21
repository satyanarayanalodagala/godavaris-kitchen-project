package com.godavariskitchen.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.godavariskitchen.enums.DineInOrderStatus;
import com.godavariskitchen.enums.PaymentMode;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.PaymentStatus;

public final class DiningLoyaltyPolicy {

    // ₹10 FOOD SUBTOTAL = 1 LOYALTY POINT

    public static final int RUPEES_PER_POINT = 10;

    private static final BigDecimal POINT_UNIT =
            BigDecimal.valueOf(RUPEES_PER_POINT);

    private DiningLoyaltyPolicy() {
    }

    // ==========================================
    // DINING ORDER DETAILS
    // ==========================================

    public record Bill(
            Long id,
            Long customerId,
            DineInOrderStatus status,
            PaymentStatus paymentStatus,
            BigDecimal subtotal,
            BigDecimal total,
            BigDecimal balance
    ) {
    }

    // ==========================================
    // PAYMENT SETTLEMENT DETAILS
    // ==========================================

    public record Settlement(
            Long orderId,
            Long customerId,
            PaymentOrderType orderType,
            PaymentStatus status,
            PaymentMode mode,
            Boolean signatureVerified,
            String currency,
            BigDecimal taxableAmount,
            BigDecimal total,
            BigDecimal paid,
            BigDecimal balance,
            BigDecimal refunded
    ) {
    }

    // ==========================================
    // LOYALTY BALANCE
    // ==========================================

    public record Balance(
            long total,
            long available,
            long diningEarned
    ) {
    }

    // ==========================================
    // CALCULATE ELIGIBLE DINING REWARD POINTS
    // ==========================================

    public static long earned(
            Long customerId,
            List<Bill> bills,
            List<Settlement> settlements) {

        Objects.requireNonNull(customerId, "customerId");

        Map<Long, List<Settlement>> byOrder =
                new HashMap<>();

        for (Settlement tx : settlements) {

            if (customerId.equals(tx.customerId())
                    && tx.orderId() != null
                    && tx.orderType()
                    == PaymentOrderType.DINE_IN_TABLE) {

                byOrder.computeIfAbsent(
                        tx.orderId(),
                        ignored -> new ArrayList<>()
                ).add(tx);
            }
        }

        Set<Long> counted = new HashSet<>();

        long points = 0L;

        for (Bill bill : bills) {

            // Only completed and fully paid orders qualify.

            if (bill.id() == null
                    || !customerId.equals(bill.customerId())
                    || bill.status() != DineInOrderStatus.COMPLETED
                    || bill.paymentStatus() != PaymentStatus.PAID
                    || !positive(bill.subtotal())
                    || !positive(bill.total())
                    || bill.total().compareTo(bill.subtotal()) < 0
                    || !zero(bill.balance())) {

                continue;
            }

            List<Settlement> linked =
                    byOrder.getOrDefault(
                            bill.id(),
                            List.of()
                    );

            // Exclude refunded orders.

            if (linked.stream().anyMatch(
                    DiningLoyaltyPolicy::refundPresent)) {

                continue;
            }

            // Require one valid, fully captured payment transaction.

            long validPayments = linked.stream()
                    .filter(tx -> validSettlement(bill, tx))
                    .count();

            if (validPayments != 1L) {

                continue;
            }

            // Prevent duplicate points.

            if (counted.add(bill.id())) {

                long earnedPoints = bill.subtotal()
                        .divideToIntegralValue(POINT_UNIT)
                        .longValueExact();

                points = Math.addExact(
                        points,
                        earnedPoints
                );
            }
        }

        return points;
    }

    // ==========================================
    // VERIFY PAYMENT SETTLEMENT
    // ==========================================

    private static boolean validSettlement(
            Bill bill,
            Settlement tx) {

        boolean verified =
                Boolean.TRUE.equals(tx.signatureVerified())
                        || tx.mode() == PaymentMode.CASH;

        return tx.status() == PaymentStatus.CAPTURED

                && verified

                && tx.mode() != null

                && "INR".equalsIgnoreCase(tx.currency())

                && same(
                        tx.taxableAmount(),
                        bill.subtotal()
                )

                && same(
                        tx.total(),
                        bill.total()
                )

                && same(
                        tx.paid(),
                        bill.total()
                )

                && zero(tx.balance())

                && zero(tx.refunded());
    }

    // ==========================================
    // CHECK REFUND STATUS
    // ==========================================

    private static boolean refundPresent(
            Settlement tx) {

        return tx.status() == PaymentStatus.REFUND_INITIATED

                || tx.status() == PaymentStatus.PARTIALLY_REFUNDED

                || tx.status() == PaymentStatus.REFUNDED

                || (tx.refunded() != null
                && tx.refunded().signum() > 0);
    }

    // ==========================================
    // AMOUNT VALIDATION HELPERS
    // ==========================================

    private static boolean zero(BigDecimal value) {

        return value != null
                && value.signum() == 0;
    }

    private static boolean positive(BigDecimal value) {

        return value != null
                && value.signum() > 0;
    }

    private static boolean same(
            BigDecimal left,
            BigDecimal right) {

        return left != null
                && right != null
                && left.compareTo(right) == 0;
    }

    // ==========================================
    // RECONCILE LOYALTY BALANCE
    // ==========================================

    public static Balance reconcile(
            long oldTotal,
            long redeemed,
            long previousDiningEarned,
            long currentDiningEarned) {

        if (oldTotal < 0
                || redeemed < 0
                || previousDiningEarned < 0
                || currentDiningEarned < 0
                || previousDiningEarned > oldTotal) {

            throw new IllegalStateException(
                    "Inconsistent loyalty balances"
            );
        }

        // Replace previous dining points instead
        // of adding duplicate points on refresh.

        long total = Math.addExact(
                oldTotal - previousDiningEarned,
                currentDiningEarned
        );

        long available = Math.max(
                0L,
                total - redeemed
        );

        return new Balance(
                total,
                available,
                currentDiningEarned
        );
    }
}