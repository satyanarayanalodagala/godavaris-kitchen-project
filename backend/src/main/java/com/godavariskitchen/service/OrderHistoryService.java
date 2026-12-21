package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.OrderHistoryRequest;
import com.godavariskitchen.dto.response.OrderHistoryResponse;

public interface OrderHistoryService {

    List<OrderHistoryResponse> getOrderHistory(
            Long customerId,
            OrderHistoryRequest request
    );

    OrderHistoryResponse getOrderById(
            Long customerId,
            Long orderId
    );
}