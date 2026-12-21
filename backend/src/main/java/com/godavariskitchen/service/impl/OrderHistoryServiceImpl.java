package com.godavariskitchen.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.OrderHistoryRequest;
import com.godavariskitchen.dto.response.OrderHistoryResponse;
import com.godavariskitchen.entity.Order;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.repository.OrderRepository;
import com.godavariskitchen.repository.OrderItemRepository;
import com.godavariskitchen.repository.OrderItemRepository.FirstItemImage;
import com.godavariskitchen.service.OrderHistoryService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderHistoryServiceImpl implements OrderHistoryService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    @Override
    @Transactional(readOnly = true)
    public List<OrderHistoryResponse> getOrderHistory(
            Long customerId,
            OrderHistoryRequest request) {

        List<Order> orders =
                orderRepository.findByCustomerIdOrderByOrderDateDesc(customerId);

        if (request != null
                && request.getStatus() != null
                && !request.getStatus().isBlank()) {

            OrderStatus status;

            try {
                status = OrderStatus.valueOf(
                        request.getStatus().trim().toUpperCase()
                );
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException(
                        "Invalid order status: " + request.getStatus()
                );
            }

            orders = orders.stream()
                    .filter(order -> order.getStatus() == status)
                    .collect(Collectors.toList());
        }

        return withFirstItemImages(customerId, orders);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderHistoryResponse getOrderById(
            Long customerId,
            Long orderId) {

        Order order = orderRepository
                .findByIdAndCustomerId(orderId, customerId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Order not found for this customer"
                        ));

        return withFirstItemImages(customerId, List.of(order)).get(0);
    }

    private List<OrderHistoryResponse> withFirstItemImages(
            Long customerId, List<Order> orders) {
        if (orders.isEmpty()) {
            return List.of();
        }

        List<Long> orderIds = orders.stream().map(Order::getId).toList();
        Map<Long, FirstItemImage> images = new HashMap<>();
        for (FirstItemImage item :
                orderItemRepository.findFirstItemImages(customerId, orderIds)) {
            images.put(item.getOrderId(), item);
        }

        return orders.stream().map(order -> {
            OrderHistoryResponse response = OrderHistoryResponse.fromEntity(order);
            FirstItemImage item = images.get(order.getId());
            if (item != null) {
                response.setFirstItem(new OrderHistoryResponse.FirstItem(
                        item.getMenuId(),
                        item.getItemName(),
                        item.getMenuName(),
                        item.getCategory() == null ? null : item.getCategory().name(),
                        item.getImageUrl()));
            }
            return response;
        }).collect(Collectors.toList());
    }
}