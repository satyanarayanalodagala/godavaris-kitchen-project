package com.godavariskitchen.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class DineInAdvancePolicy {

    private DineInAdvancePolicy() {
        // Prevent utility class instantiation
    }

    // ==========================================
    // CALCULATE REQUIRED ADVANCE PAYMENT
    // ==========================================

    public static BigDecimal requiredAmount(
            BigDecimal total,
            BigDecimal percentage) {

        if (total == null || total.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Food order total must be greater than zero."
            );
        }

        if (percentage == null
                || percentage.signum() < 0
                || percentage.compareTo(
                        new BigDecimal("100")) > 0) {

            throw new IllegalArgumentException(
                    "Advance percentage must be between 0 and 100."
            );
        }

        return total.multiply(percentage)
                .movePointLeft(2)
                .setScale(2, RoundingMode.HALF_UP);
    }
}