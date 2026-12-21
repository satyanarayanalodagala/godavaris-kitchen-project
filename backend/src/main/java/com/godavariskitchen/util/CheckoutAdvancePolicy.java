package com.godavariskitchen.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Mandatory 50% advance for cart checkout delivery orders. */
public final class CheckoutAdvancePolicy {

    private static final BigDecimal HALF = new BigDecimal("0.50");

    private CheckoutAdvancePolicy() {
    }

    public static BigDecimal requiredAdvance(BigDecimal total) {
        if (total == null || total.signum() <= 0) {
            throw new IllegalArgumentException("Invalid checkout order total.");
        }
        BigDecimal exactTotal = total.setScale(2, RoundingMode.UNNECESSARY);
        return exactTotal.multiply(HALF).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal remainingBalance(BigDecimal total) {
        return total.subtract(requiredAdvance(total))
                .setScale(2, RoundingMode.UNNECESSARY);
    }
}
