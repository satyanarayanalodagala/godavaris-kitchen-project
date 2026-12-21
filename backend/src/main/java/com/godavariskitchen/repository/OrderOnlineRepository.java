
package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.godavariskitchen.entity.OrderOnline;
import com.godavariskitchen.entity.OrderOnlineStatus;

public interface OrderOnlineRepository extends JpaRepository<OrderOnline, Long> {

    List<OrderOnline> findByCustomerId(Long customerId);

    List<OrderOnline> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<OrderOnline> findByStatus(OrderOnlineStatus status);

    List<OrderOnline> findByMenuItemId(Long menuItemId);

    List<OrderOnline> findByCustomerIdAndStatus(
            Long customerId,
            OrderOnlineStatus status
    );

    // ==========================================
    // FEATURE #63: POPULAR ITEMS
    // Count total delivered quantities per menu item
    // ==========================================

    @Query("""
            SELECT o.menuItemId, SUM(o.quantity)
            FROM OrderOnline o
            WHERE o.status = :status
            GROUP BY o.menuItemId
            ORDER BY SUM(o.quantity) DESC
            """)
    List<Object[]> findPopularMenuItems(
            @Param("status") OrderOnlineStatus status
    );
}
