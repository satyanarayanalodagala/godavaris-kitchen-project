
package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.OrderOnlineRequest;
import com.godavariskitchen.dto.response.OrderOnlineResponse;

public interface OrderOnlineService {

    // Create a new online order
    OrderOnlineResponse createOrderOnline(OrderOnlineRequest request);

    // Get order by ID
    OrderOnlineResponse getOrderOnlineById(Long id);

    // Get all online orders
    List<OrderOnlineResponse> getAllOrderOnline();

    // Get all orders of a customer
    List<OrderOnlineResponse> getOrderOnlineByCustomerId(Long customerId);

    // Update an order
    OrderOnlineResponse updateOrderOnline(
            Long id,
            OrderOnlineRequest request);

    // Confirm an order
    OrderOnlineResponse confirmOrderOnline(Long id);

    // Mark order as delivered
    OrderOnlineResponse markOrderOnlineAsDelivered(Long id);

    // Cancel an order
    OrderOnlineResponse cancelOrderOnline(Long id);

    // Delete an order
    void deleteOrderOnline(Long id);
}
