
package com.godavariskitchen.service;

import com.godavariskitchen.entity.Order;

public interface OrderService {

    // ==========================================
    // GET ORDER FOR CUSTOMER
    // ==========================================

    Order getOrderById(
            Long customerId,
            Long orderId
    );
}

