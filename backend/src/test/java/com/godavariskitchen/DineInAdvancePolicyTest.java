package com.godavariskitchen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.godavariskitchen.util.DineInAdvancePolicy;

public class DineInAdvancePolicyTest {

    private static final BigDecimal FIFTY_PERCENT =
            new BigDecimal("50");

    // ==========================================
    // 1. TEST 50% ADVANCE PAYMENT
    // ==========================================

    @Test
    void calculatesFiftyPercentAdvance() {

        assertEquals(
                new BigDecimal("500.00"),
                DineInAdvancePolicy.requiredAmount(
                        new BigDecimal("1000.00"),
                        FIFTY_PERCENT
                )
        );

        assertEquals(
                new BigDecimal("525.00"),
                DineInAdvancePolicy.requiredAmount(
                        new BigDecimal("1050.00"),
                        FIFTY_PERCENT
                )
        );
    }

    // ==========================================
    // 2. TEST REMAINING BALANCE
    // ==========================================

    @Test
    void calculatesRemainingBalance() {

        BigDecimal total = new BigDecimal("1050.00");

        BigDecimal advance =
                DineInAdvancePolicy.requiredAmount(
                        total,
                        FIFTY_PERCENT
                );

        BigDecimal balance = total.subtract(advance);

        assertEquals(new BigDecimal("525.00"), advance);

        assertEquals(new BigDecimal("525.00"), balance);

        assertEquals(total, advance.add(balance));
    }

    // ==========================================
    // 3. TEST DECIMAL ROUNDING
    // ==========================================

    @Test
    void roundsAdvanceToTwoDecimalPlaces() {

        assertEquals(
                new BigDecimal("100.00"),
                DineInAdvancePolicy.requiredAmount(
                        new BigDecimal("199.99"),
                        FIFTY_PERCENT
                )
        );

        assertEquals(
                new BigDecimal("0.01"),
                DineInAdvancePolicy.requiredAmount(
                        new BigDecimal("0.01"),
                        FIFTY_PERCENT
                )
        );
    }

    // ==========================================
    // 4. TEST REMAINING BALANCE AFTER ROUNDING
    // ==========================================

    @Test
    void remainingBalanceUsesRoundedAdvance() {

        BigDecimal total = new BigDecimal("199.99");

        BigDecimal advance =
                DineInAdvancePolicy.requiredAmount(
                        total,
                        FIFTY_PERCENT
                );

        BigDecimal balance = total.subtract(advance);

        assertEquals(new BigDecimal("100.00"), advance);

        assertEquals(new BigDecimal("99.99"), balance);

        assertEquals(total, advance.add(balance));
    }

    // ==========================================
    // 5. TEST CONFIGURED ADVANCE PERCENTAGE
    // ==========================================

    @Test
    void respectsConfiguredAdvancePercentage() {

        BigDecimal total = new BigDecimal("1000.00");

        assertEquals(
                new BigDecimal("250.00"),
                DineInAdvancePolicy.requiredAmount(
                        total,
                        new BigDecimal("25")
                )
        );

        assertEquals(
                new BigDecimal("0.00"),
                DineInAdvancePolicy.requiredAmount(
                        total,
                        BigDecimal.ZERO
                )
        );

        assertEquals(
                new BigDecimal("1000.00"),
                DineInAdvancePolicy.requiredAmount(
                        total,
                        new BigDecimal("100")
                )
        );
    }

    // ==========================================
    // 6. TEST INVALID ORDER AMOUNTS
    // ==========================================

    @Test
    void rejectsInvalidOrderAmount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DineInAdvancePolicy.requiredAmount(
                        null,
                        FIFTY_PERCENT
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> DineInAdvancePolicy.requiredAmount(
                        BigDecimal.ZERO,
                        FIFTY_PERCENT
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> DineInAdvancePolicy.requiredAmount(
                        new BigDecimal("-100"),
                        FIFTY_PERCENT
                )
        );
    }

    // ==========================================
    // 7. TEST INVALID ADVANCE PERCENTAGES
    // ==========================================

    @Test
    void rejectsInvalidAdvancePercentage() {

        BigDecimal total = new BigDecimal("1000.00");

        assertThrows(
                IllegalArgumentException.class,
                () -> DineInAdvancePolicy.requiredAmount(
                        total,
                        null
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> DineInAdvancePolicy.requiredAmount(
                        total,
                        new BigDecimal("-1")
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> DineInAdvancePolicy.requiredAmount(
                        total,
                        new BigDecimal("101")
                )
        );
    }
}