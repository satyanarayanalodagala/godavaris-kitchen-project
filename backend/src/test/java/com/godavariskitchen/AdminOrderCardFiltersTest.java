package com.godavariskitchen;

import com.godavariskitchen.controller.AdminCheckoutOrderController;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static com.godavariskitchen.enums.OrderStatus.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminOrderCardFiltersTest {

    private final EntityManager em = mock(EntityManager.class);
    private final AdminCheckoutOrderController controller =
        new AdminCheckoutOrderController(em);

    @SuppressWarnings("unchecked")
    private TypedQuery<Object[]> mockOrders(List<Object[]> counts) {
        TypedQuery<Object[]> grouped = mock(TypedQuery.class, RETURNS_SELF);
        TypedQuery<Object[]> list = mock(TypedQuery.class, RETURNS_SELF);
        when(em.createQuery(contains("group by o.status"), eq(Object[].class)))
            .thenReturn(grouped);
        when(em.createQuery(contains("order by o.orderDate"), eq(Object[].class)))
            .thenReturn(list);
        when(grouped.getResultList()).thenReturn(counts);
        when(list.getResultList()).thenReturn(List.of());
        return list;
    }

    @Test
    void inProgressFiltersAllFourStagesBeforePagination() {
        var query = mockOrders(List.of(
            new Object[]{PLACED, 6L}, new Object[]{CONFIRMED, 2L},
            new Object[]{PREPARING, 3L}, new Object[]{READY, 4L},
            new Object[]{OUT_FOR_DELIVERY, 5L},
            new Object[]{DELIVERED, 7L}, new Object[]{CANCELLED, 8L}
        ));

        var result = controller.list("", "IN_PROGRESS", null, null, 1, 5, "newest");

        assertEquals(14L, result.total());
        assertEquals(3L, result.pages());
        assertEquals(1, result.page());
        assertEquals(6L, result.statusCounts().get("PLACED").longValue());
        assertEquals(7L, result.statusCounts().get("DELIVERED").longValue());
        verify(em).createQuery(contains("o.status in :selectedStatuses"), eq(Object[].class));
        verify(query).setParameter("selectedStatuses",
            List.of(CONFIRMED, PREPARING, READY, OUT_FOR_DELIVERY));
        verify(query).setFirstResult(5);
        verify(query).setMaxResults(5);
    }

    @Test
    void individualStatusKeepsUnfilteredSummaryCounts() {
        var query = mockOrders(List.of(
            new Object[]{PLACED, 3L}, new Object[]{DELIVERED, 2L}
        ));
        var result = controller.list("", "DELIVERED", null, null, 0, 15, "newest");
        assertEquals(2L, result.total());
        assertEquals(3L, result.statusCounts().get("PLACED").longValue());
        verify(query).setParameter("selectedStatuses", List.of(DELIVERED));
    }

    @Test
    void allOrdersDoesNotApplyStatusPredicate() {
        var query = mockOrders(List.of(
            new Object[]{PLACED, 3L}, new Object[]{DELIVERED, 2L}
        ));
        var result = controller.list("", "", null, null, 0, 15, "newest");
        assertEquals(5L, result.total());
        verify(query, never()).setParameter(eq("selectedStatuses"), any(Object.class));
    }

    @Test
    void emptyGroupReturnsZeroResultsAndKeepsOtherCounts() {
        mockOrders(List.<Object[]>of(new Object[]{DELIVERED, 2L}));
        var result = controller.list("", "IN_PROGRESS", null, null, 2, 15, "newest");
        assertEquals(0L, result.total());
        assertEquals(0L, result.pages());
        assertEquals(0, result.page());
        assertEquals(2L, result.statusCounts().get("DELIVERED").longValue());
    }

    @Test
    void unknownStatusIsRejectedBeforeDatabaseQueries() {
        var error = assertThrows(ResponseStatusException.class,
            () -> controller.list("", "UNKNOWN", null, null, 0, 15, "newest"));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(em);
    }
}
