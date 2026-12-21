
package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.godavariskitchen.dto.request.OrderOnlineRequest;
import com.godavariskitchen.dto.response.OrderOnlineResponse;
import com.godavariskitchen.service.OrderOnlineService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/order-online")
public class OrderOnlineController {

    private final OrderOnlineService orderOnlineService;

    public OrderOnlineController(OrderOnlineService orderOnlineService) {
        this.orderOnlineService = orderOnlineService;
    }

    // Create a new online order
    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<OrderOnlineResponse> createOrderOnline(
            @Valid @RequestBody OrderOnlineRequest request) {

        OrderOnlineResponse response =
                orderOnlineService.createOrderOnline(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get order by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<OrderOnlineResponse> getOrderOnlineById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                orderOnlineService.getOrderOnlineById(id)
        );
    }

    // Get all orders
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<OrderOnlineResponse>> getAllOrderOnline() {

        return ResponseEntity.ok(
                orderOnlineService.getAllOrderOnline()
        );
    }

    // Get orders by customer
    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<List<OrderOnlineResponse>> getOrderOnlineByCustomerId(
            @PathVariable Long customerId) {

        return ResponseEntity.ok(
                orderOnlineService.getOrderOnlineByCustomerId(customerId)
        );
    }

    // Update order
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<OrderOnlineResponse> updateOrderOnline(
            @PathVariable Long id,
            @Valid @RequestBody OrderOnlineRequest request) {

        return ResponseEntity.ok(
                orderOnlineService.updateOrderOnline(id, request)
        );
    }

    // Confirm order
    @PutMapping("/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrderOnlineResponse> confirmOrderOnline(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                orderOnlineService.confirmOrderOnline(id)
        );
    }

    // Mark order as delivered
    @PutMapping("/{id}/deliver")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OrderOnlineResponse> markOrderOnlineAsDelivered(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                orderOnlineService.markOrderOnlineAsDelivered(id)
        );
    }

    // Cancel order
    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<OrderOnlineResponse> cancelOrderOnline(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                orderOnlineService.cancelOrderOnline(id)
        );
    }

    // Delete order
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteOrderOnline(
            @PathVariable Long id) {

        orderOnlineService.deleteOrderOnline(id);

        return ResponseEntity.noContent().build();
    }
}
