
package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.OrderOnlineRequest;
import com.godavariskitchen.dto.response.OrderOnlineResponse;
import com.godavariskitchen.entity.OrderOnline;
import com.godavariskitchen.entity.OrderOnlineStatus;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.OrderOnlineRepository;
import com.godavariskitchen.service.OrderOnlineService;

@Service
@Transactional
public class OrderOnlineServiceImpl implements OrderOnlineService {

    private final OrderOnlineRepository orderOnlineRepository;

    public OrderOnlineServiceImpl(OrderOnlineRepository orderOnlineRepository) {
        this.orderOnlineRepository = orderOnlineRepository;
    }

    // ================= CREATE ORDER ONLINE =================

    @Override
    public OrderOnlineResponse createOrderOnline(OrderOnlineRequest request) {

        OrderOnline orderOnline = OrderOnline.builder()
                .customerId(request.getCustomerId())
                .menuItemId(request.getMenuItemId())
                .quantity(request.getQuantity())
                .totalAmount(request.getTotalAmount())
                .status(OrderOnlineStatus.PENDING)
                .deliveryAddress(request.getDeliveryAddress())
                .specialInstructions(request.getSpecialInstructions())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        OrderOnline savedOrder =
                orderOnlineRepository.saveAndFlush(orderOnline);

        return mapToResponse(savedOrder);
    }

    // ================= GET ORDER BY ID =================

    @Override
    @Transactional(readOnly = true)
    public OrderOnlineResponse getOrderOnlineById(Long id) {

        OrderOnline orderOnline =
                orderOnlineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Order online not found"
                                )
                        );

        return mapToResponse(orderOnline);
    }

    // ================= GET ALL ORDERS =================

    @Override
    @Transactional(readOnly = true)
    public List<OrderOnlineResponse> getAllOrderOnline() {

        return orderOnlineRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // ================= GET ORDERS BY CUSTOMER =================

    @Override
    @Transactional(readOnly = true)
    public List<OrderOnlineResponse> getOrderOnlineByCustomerId(
            Long customerId) {

        return orderOnlineRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // ================= UPDATE ORDER ONLINE =================

    @Override
    public OrderOnlineResponse updateOrderOnline(
            Long id,
            OrderOnlineRequest request) {

        OrderOnline orderOnline =
                orderOnlineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Order online not found"
                                )
                        );

        orderOnline.setCustomerId(request.getCustomerId());
        orderOnline.setMenuItemId(request.getMenuItemId());
        orderOnline.setQuantity(request.getQuantity());
        orderOnline.setTotalAmount(request.getTotalAmount());
        orderOnline.setDeliveryAddress(request.getDeliveryAddress());
        orderOnline.setSpecialInstructions(
                request.getSpecialInstructions()
        );
        orderOnline.setUpdatedAt(LocalDateTime.now());

        OrderOnline updatedOrder =
                orderOnlineRepository.saveAndFlush(orderOnline);

        return mapToResponse(updatedOrder);
    }

    // ================= CONFIRM ORDER =================

    @Override
    public OrderOnlineResponse confirmOrderOnline(Long id) {

        OrderOnline orderOnline =
                orderOnlineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Order online not found"
                                )
                        );

        orderOnline.setStatus(OrderOnlineStatus.CONFIRMED);
        orderOnline.setUpdatedAt(LocalDateTime.now());

        OrderOnline confirmedOrder =
                orderOnlineRepository.saveAndFlush(orderOnline);

        return mapToResponse(confirmedOrder);
    }

    // ================= MARK ORDER AS DELIVERED =================

    @Override
    public OrderOnlineResponse markOrderOnlineAsDelivered(Long id) {

        OrderOnline orderOnline =
                orderOnlineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Order online not found"
                                )
                        );

        if (orderOnline.getStatus() == OrderOnlineStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Cancelled orders cannot be marked as delivered"
            );
        }

        orderOnline.setStatus(OrderOnlineStatus.DELIVERED);
        orderOnline.setUpdatedAt(LocalDateTime.now());

        OrderOnline deliveredOrder =
                orderOnlineRepository.saveAndFlush(orderOnline);

        return mapToResponse(deliveredOrder);
    }

    // ================= CANCEL ORDER =================

    @Override
    public OrderOnlineResponse cancelOrderOnline(Long id) {

        OrderOnline orderOnline =
                orderOnlineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Order online not found"
                                )
                        );

        orderOnline.setStatus(OrderOnlineStatus.CANCELLED);
        orderOnline.setUpdatedAt(LocalDateTime.now());

        OrderOnline cancelledOrder =
                orderOnlineRepository.saveAndFlush(orderOnline);

        return mapToResponse(cancelledOrder);
    }

    // ================= DELETE ORDER =================

    @Override
    public void deleteOrderOnline(Long id) {

        OrderOnline orderOnline =
                orderOnlineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Order online not found"
                                )
                        );

        orderOnlineRepository.delete(orderOnline);
        orderOnlineRepository.flush();
    }

    // ================= MAP ENTITY TO RESPONSE =================

    private OrderOnlineResponse mapToResponse(
            OrderOnline orderOnline) {

        return OrderOnlineResponse.builder()
                .id(orderOnline.getId())
                .customerId(orderOnline.getCustomerId())
                .menuItemId(orderOnline.getMenuItemId())
                .quantity(orderOnline.getQuantity())
                .totalAmount(orderOnline.getTotalAmount())
                .status(orderOnline.getStatus())
                .deliveryAddress(orderOnline.getDeliveryAddress())
                .specialInstructions(
                        orderOnline.getSpecialInstructions()
                )
                .createdAt(orderOnline.getCreatedAt())
                .updatedAt(orderOnline.getUpdatedAt())
                .build();
    }
}
