package com.godavariskitchen.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.AcceptKitchenOrderRequest;
import com.godavariskitchen.dto.request.CreateKitchenTicketRequest;
import com.godavariskitchen.dto.request.KitchenEtaRequest;
import com.godavariskitchen.dto.request.KitchenNoteRequest;
import com.godavariskitchen.dto.request.KitchenPriorityRequest;
import com.godavariskitchen.dto.request.KitchenStatusActionRequest;
import com.godavariskitchen.dto.request.QueueManagementRequest;
import com.godavariskitchen.dto.response.ApiResponse;
import com.godavariskitchen.dto.response.KitchenDailySummaryResponse;
import com.godavariskitchen.dto.response.KitchenDashboardResponse;
import com.godavariskitchen.dto.response.KitchenPerformanceResponse;
import com.godavariskitchen.dto.response.KitchenQueueOverviewResponse;
import com.godavariskitchen.dto.response.KitchenTicketResponse;
import com.godavariskitchen.dto.response.KitchenTimelineEventResponse;
import com.godavariskitchen.enums.KitchenOrderStatus;
import com.godavariskitchen.enums.KitchenStation;
import com.godavariskitchen.service.KitchenManagementService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/kitchen")
@RequiredArgsConstructor
public class KitchenManagementController {

    private final KitchenManagementService kitchenService;

    private <T> ApiResponse<T> okResponse(String message, T data) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setSuccess(true);
        response.setMessage(message);
        response.setData(data);
        return response;
    }

    // ==========================================
    // #149 KITCHEN DASHBOARD
    // ==========================================
    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenDashboardResponse>> getKitchenDashboard() {
        KitchenDashboardResponse data = kitchenService.getKitchenDashboard();
        return ResponseEntity.ok(okResponse("Kitchen dashboard retrieved successfully", data));
    }

    // ==========================================
    // #150 NEW ORDERS (DISPATCH INTO KITCHEN & VIEW NEW QUEUE)
    // ==========================================
    @PostMapping("/orders")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenTicketResponse>> createIncomingKitchenOrder(
            @Valid @RequestBody CreateKitchenTicketRequest request) {
        KitchenTicketResponse data = kitchenService.createIncomingKitchenOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(okResponse("Kitchen Order Ticket (KOT) created in NEW queue", data));
    }

    @GetMapping("/orders/new")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<List<KitchenTicketResponse>>> getNewOrders() {
        List<KitchenTicketResponse> data = kitchenService.getNewOrders();
        return ResponseEntity.ok(okResponse("New kitchen orders retrieved", data));
    }

    // ==========================================
    // #151 ACCEPT ORDERS
    // ==========================================
    @PostMapping("/orders/{ticketId}/accept")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenTicketResponse>> acceptOrder(
            @PathVariable Long ticketId,
            @RequestBody(required = false) AcceptKitchenOrderRequest request) {
        KitchenTicketResponse data = kitchenService.acceptOrder(ticketId, request);
        return ResponseEntity.ok(okResponse("Kitchen order accepted and assigned", data));
    }

    @GetMapping("/orders/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<List<KitchenTicketResponse>>> getOrdersByStatus(
            @PathVariable KitchenOrderStatus status) {
        List<KitchenTicketResponse> data = kitchenService.getOrdersByStatus(status);
        return ResponseEntity.ok(okResponse("Kitchen orders filtered by status " + status, data));
    }

    // ==========================================
    // #152 PREPARING
    // ==========================================
    @PostMapping("/orders/{ticketId}/preparing")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenTicketResponse>> markPreparing(
            @PathVariable Long ticketId,
            @RequestBody(required = false) KitchenStatusActionRequest request) {
        KitchenTicketResponse data = kitchenService.markPreparing(ticketId, request);
        return ResponseEntity.ok(okResponse("Kitchen order marked as PREPARING", data));
    }

    // ==========================================
    // #153 READY
    // ==========================================
    @PostMapping("/orders/{ticketId}/ready")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenTicketResponse>> markReady(
            @PathVariable Long ticketId,
            @RequestBody(required = false) KitchenStatusActionRequest request) {
        KitchenTicketResponse data = kitchenService.markReady(ticketId, request);
        return ResponseEntity.ok(okResponse("Kitchen order marked as READY", data));
    }

    // ==========================================
    // #154 PACKED
    // ==========================================
    @PostMapping("/orders/{ticketId}/packed")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenTicketResponse>> markPacked(
            @PathVariable Long ticketId,
            @RequestBody(required = false) KitchenStatusActionRequest request) {
        KitchenTicketResponse data = kitchenService.markPacked(ticketId, request);
        return ResponseEntity.ok(okResponse("Kitchen order marked as PACKED", data));
    }

    // ==========================================
    // #155 SERVED
    // ==========================================
    @PostMapping("/orders/{ticketId}/served")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenTicketResponse>> markServed(
            @PathVariable Long ticketId,
            @RequestBody(required = false) KitchenStatusActionRequest request) {
        KitchenTicketResponse data = kitchenService.markServed(ticketId, request);
        return ResponseEntity.ok(okResponse("Kitchen order marked as SERVED", data));
    }

    // ==========================================
    // #156 PRIORITY QUEUE
    // ==========================================
    @GetMapping("/priority-queue")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<List<KitchenTicketResponse>>> getPriorityQueue(
            @RequestParam(required = false) KitchenStation station) {
        List<KitchenTicketResponse> data = kitchenService.getPriorityQueue(station);
        return ResponseEntity.ok(okResponse("Kitchen priority queue retrieved", data));
    }

    @PatchMapping("/orders/{ticketId}/priority")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenTicketResponse>> updateTicketPriority(
            @PathVariable Long ticketId,
            @Valid @RequestBody KitchenPriorityRequest request) {
        KitchenTicketResponse data = kitchenService.updateTicketPriority(ticketId, request);
        return ResponseEntity.ok(okResponse("Kitchen order priority updated", data));
    }

    // ==========================================
    // #157 KITCHEN NOTES
    // ==========================================
    @PatchMapping("/orders/{ticketId}/notes")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenTicketResponse>> updateKitchenNotes(
            @PathVariable Long ticketId,
            @Valid @RequestBody KitchenNoteRequest request) {
        KitchenTicketResponse data = kitchenService.updateKitchenNotes(ticketId, request);
        return ResponseEntity.ok(okResponse("Kitchen notes updated", data));
    }

    // ==========================================
    // #158 ESTIMATED COMPLETION TIME
    // ==========================================
    @PatchMapping("/orders/{ticketId}/eta")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenTicketResponse>> updateEstimatedCompletionTime(
            @PathVariable Long ticketId,
            @Valid @RequestBody KitchenEtaRequest request) {
        KitchenTicketResponse data = kitchenService.updateEstimatedCompletionTime(ticketId, request);
        return ResponseEntity.ok(okResponse("Estimated completion time updated", data));
    }

    // ==========================================
    // #159 DAILY SUMMARY
    // ==========================================
    @GetMapping("/daily-summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenDailySummaryResponse>> getDailySummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        KitchenDailySummaryResponse data = kitchenService.getDailySummary(date);
        return ResponseEntity.ok(okResponse("Kitchen daily summary retrieved", data));
    }

    // ==========================================
    // #160 KITCHEN PERFORMANCE
    // ==========================================
    @GetMapping("/performance")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenPerformanceResponse>> getKitchenPerformance(
            @RequestParam(required = false, defaultValue = "7") Integer days) {
        KitchenPerformanceResponse data = kitchenService.getKitchenPerformance(days);
        return ResponseEntity.ok(okResponse("Kitchen performance metrics retrieved", data));
    }

    // ==========================================
    // #161 COMPLETED ORDERS
    // ==========================================
    @GetMapping("/orders/completed")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<List<KitchenTicketResponse>>> getCompletedOrders(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        List<KitchenTicketResponse> data = kitchenService.getCompletedOrders(date);
        return ResponseEntity.ok(okResponse("Completed kitchen orders retrieved", data));
    }

    // ==========================================
    // #162 ORDER TIMELINE
    // ==========================================
    @GetMapping("/orders/{ticketId}/timeline")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<List<KitchenTimelineEventResponse>>> getOrderTimeline(
            @PathVariable Long ticketId) {
        List<KitchenTimelineEventResponse> data = kitchenService.getOrderTimeline(ticketId);
        return ResponseEntity.ok(okResponse("Kitchen order timeline retrieved", data));
    }

    // ==========================================
    // #163 QUEUE MANAGEMENT
    // ==========================================
    @GetMapping("/queue")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<KitchenQueueOverviewResponse>> getQueueOverview() {
        KitchenQueueOverviewResponse data = kitchenService.getQueueOverview();
        return ResponseEntity.ok(okResponse("Kitchen queue overview retrieved", data));
    }

    @PutMapping("/queue")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF')")
    public ResponseEntity<ApiResponse<KitchenQueueOverviewResponse>> manageQueue(
            @RequestBody(required = false) QueueManagementRequest request) {
        KitchenQueueOverviewResponse data = kitchenService.manageQueue(request);
        return ResponseEntity.ok(okResponse("Kitchen queue configuration & ordering updated", data));
    }
}