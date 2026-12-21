package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.OrderHistoryRequest;
import com.godavariskitchen.dto.response.OrderHistoryResponse;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.OrderHistoryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/orders")
@RequiredArgsConstructor
public class OrderHistoryController {

    private final OrderHistoryService orderHistoryService;

    @GetMapping
    public ResponseEntity<List<OrderHistoryResponse>> getOrderHistory(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody(required = false) OrderHistoryRequest request) {

        Long customerId = userDetails.getUser().getId();

        List<OrderHistoryResponse> response =
                orderHistoryService.getOrderHistory(customerId, request);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderHistoryResponse> getOrderById(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long orderId) {

        Long customerId = userDetails.getUser().getId();

        OrderHistoryResponse response =
                orderHistoryService.getOrderById(customerId, orderId);

        return ResponseEntity.ok(response);
    }
}