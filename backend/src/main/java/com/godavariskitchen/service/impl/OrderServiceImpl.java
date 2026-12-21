package com.godavariskitchen.service.impl;

import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.entity.Order;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.OrderRepository;
import com.godavariskitchen.service.OrderService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;

    // ==========================================
    // GET ORDER FOR CUSTOMER
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Order getOrderById(
            Long customerId,
            Long orderId) {

        Order order = orderRepository
                .findByIdAndCustomerId(
                        orderId,
                        customerId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found for this customer"
                        )
                );

        Hibernate.initialize(order.getUser());

        return order;
    }
}