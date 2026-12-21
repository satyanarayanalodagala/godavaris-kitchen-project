package com.godavariskitchen;

import com.godavariskitchen.controller.AdminCheckoutOrderController;
import com.godavariskitchen.entity.Order;
import com.godavariskitchen.enums.OrderStatus;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

import static com.godavariskitchen.enums.OrderStatus.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminCheckoutOrderControllerTest {

    private final EntityManager em = mock(EntityManager.class);

    private final AdminCheckoutOrderController controller =
            new AdminCheckoutOrderController(em);

    private List<OrderStatus> allowed(OrderStatus status) {
        return ReflectionTestUtils.invokeMethod(
                AdminCheckoutOrderController.class,
                "allowed",
                status
        );
    }

    // ==========================================
    // TEST 1: ORDER STATUS WORKFLOW
    // ==========================================

    @Test
    void lifecycleDoesNotPermitSkippingStepsOrReopeningOrders() {

        assertEquals(
                List.of(CONFIRMED, CANCELLED),
                allowed(PLACED)
        );

        assertEquals(
                List.of(PREPARING, CANCELLED),
                allowed(CONFIRMED)
        );

        assertEquals(
                List.of(READY),
                allowed(PREPARING)
        );

        assertEquals(
                List.of(OUT_FOR_DELIVERY),
                allowed(READY)
        );

        assertEquals(
                List.of(DELIVERED),
                allowed(OUT_FOR_DELIVERY)
        );

        assertTrue(allowed(DELIVERED).isEmpty());

        assertTrue(allowed(CANCELLED).isEmpty());
    }

    // ==========================================
    // TEST 2: INVALID PAGINATION
    // ==========================================

    @Test
    void invalidPageIsRejectedBeforeDatabaseQueries() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> controller.list(
                        "",
                        null,
                        null,
                        null,
                        0,
                        101,
                        "newest"
                )
        );

        assertEquals(400, error.getStatusCode().value());

        verifyNoInteractions(em);
    }

    // ==========================================
    // TEST 3: INVALID DATE RANGE
    // ==========================================

    @Test
    void reversedDateRangeIsRejected() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> controller.list(
                        "",
                        null,
                        LocalDate.of(2026, 12, 9),
                        LocalDate.of(2026, 12, 8),
                        0,
                        15,
                        "newest"
                )
        );

        assertEquals(400, error.getStatusCode().value());

        verifyNoInteractions(em);
    }

    // ==========================================
    // TEST 4: INVALID SORT OPTION
    // ==========================================

    @Test
    void unknownSortIsRejectedBeforeDatabaseQueries() {

        var error = assertThrows(
                ResponseStatusException.class,
                () -> controller.list(
                        "",
                        null,
                        null,
                        null,
                        0,
                        15,
                        "unexpected"
                )
        );

        assertEquals(400, error.getStatusCode().value());

        verifyNoInteractions(em);
    }

    // ==========================================
    // TEST 5: CONCURRENT STATUS PROTECTION
    // ==========================================

    @Test
    void staleExpectedStatusCannotOverwriteNewerStatus() {

        Order order = new Order();

        order.setStatus(OrderStatus.PREPARING);

        when(
                em.find(
                        Order.class,
                        17L,
                        LockModeType.PESSIMISTIC_WRITE
                )
        ).thenReturn(order);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> controller.update(
                        17L,
                        new AdminCheckoutOrderController.UpdateStatus(
                                PLACED,
                                CONFIRMED,
                                ""
                        ),
                        null
                )
        );

        assertEquals(409, error.getStatusCode().value());

        assertEquals(PREPARING, order.getStatus());

        verify(em, never()).persist(any());
    }

    // ==========================================
    // TEST 6: ORDER NOT FOUND
    // ==========================================

    @Test
    void unknownOrderCannotBeChanged() {

        when(
                em.find(
                        Order.class,
                        18L,
                        LockModeType.PESSIMISTIC_WRITE
                )
        ).thenReturn(null);

        var error = assertThrows(
                ResponseStatusException.class,
                () -> controller.update(
                        18L,
                        new AdminCheckoutOrderController.UpdateStatus(
                                PLACED,
                                CONFIRMED,
                                ""
                        ),
                        null
                )
        );

        assertEquals(404, error.getStatusCode().value());

        verify(em, never()).persist(any());
    }
}