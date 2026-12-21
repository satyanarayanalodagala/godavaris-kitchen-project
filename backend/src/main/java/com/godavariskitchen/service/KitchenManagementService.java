package com.godavariskitchen.service;

import java.time.LocalDate;
import java.util.List;

import com.godavariskitchen.dto.request.AcceptKitchenOrderRequest;
import com.godavariskitchen.dto.request.CreateKitchenTicketRequest;
import com.godavariskitchen.dto.request.KitchenEtaRequest;
import com.godavariskitchen.dto.request.KitchenNoteRequest;
import com.godavariskitchen.dto.request.KitchenPriorityRequest;
import com.godavariskitchen.dto.request.KitchenStatusActionRequest;
import com.godavariskitchen.dto.request.QueueManagementRequest;
import com.godavariskitchen.dto.response.KitchenDailySummaryResponse;
import com.godavariskitchen.dto.response.KitchenDashboardResponse;
import com.godavariskitchen.dto.response.KitchenPerformanceResponse;
import com.godavariskitchen.dto.response.KitchenQueueOverviewResponse;
import com.godavariskitchen.dto.response.KitchenTicketResponse;
import com.godavariskitchen.dto.response.KitchenTimelineEventResponse;
import com.godavariskitchen.enums.KitchenOrderStatus;
import com.godavariskitchen.enums.KitchenStation;

public interface KitchenManagementService {

    // #149 Kitchen Dashboard
    KitchenDashboardResponse getKitchenDashboard();

    // #150 New Orders (Create incoming KOT + List NEW queue)
    KitchenTicketResponse createIncomingKitchenOrder(CreateKitchenTicketRequest request);
    List<KitchenTicketResponse> getNewOrders();

    // #151 Accept Orders
    KitchenTicketResponse acceptOrder(Long ticketId, AcceptKitchenOrderRequest request);
    List<KitchenTicketResponse> getOrdersByStatus(KitchenOrderStatus status);

    // #152 Preparing
    KitchenTicketResponse markPreparing(Long ticketId, KitchenStatusActionRequest request);

    // #153 Ready
    KitchenTicketResponse markReady(Long ticketId, KitchenStatusActionRequest request);

    // #154 Packed
    KitchenTicketResponse markPacked(Long ticketId, KitchenStatusActionRequest request);

    // #155 Served
    KitchenTicketResponse markServed(Long ticketId, KitchenStatusActionRequest request);

    // #156 Priority Queue
    List<KitchenTicketResponse> getPriorityQueue(KitchenStation station);
    KitchenTicketResponse updateTicketPriority(Long ticketId, KitchenPriorityRequest request);

    // #157 Kitchen Notes
    KitchenTicketResponse updateKitchenNotes(Long ticketId, KitchenNoteRequest request);

    // #158 Estimated Completion Time
    KitchenTicketResponse updateEstimatedCompletionTime(Long ticketId, KitchenEtaRequest request);

    // #159 Daily Summary
    KitchenDailySummaryResponse getDailySummary(LocalDate date);

    // #160 Kitchen Performance
    KitchenPerformanceResponse getKitchenPerformance(Integer days);

    // #161 Completed Orders
    List<KitchenTicketResponse> getCompletedOrders(LocalDate date);

    // #162 Order Timeline
    List<KitchenTimelineEventResponse> getOrderTimeline(Long ticketId);

    // #163 Queue Management
    KitchenQueueOverviewResponse getQueueOverview();
    KitchenQueueOverviewResponse manageQueue(QueueManagementRequest request);
}