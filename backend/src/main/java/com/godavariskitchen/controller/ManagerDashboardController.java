package com.godavariskitchen.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.DailyExpenseRequest;
import com.godavariskitchen.dto.request.InventoryStockRequest;
import com.godavariskitchen.dto.request.ManagerLoginRequest;
import com.godavariskitchen.dto.request.StaffShiftRequest;
import com.godavariskitchen.dto.request.SupportTicketRequest;
import com.godavariskitchen.dto.request.TicketStatusUpdateRequest;
import com.godavariskitchen.dto.response.AverageRatingResponse;
import com.godavariskitchen.dto.response.CustomerCountResponse;
import com.godavariskitchen.dto.response.CustomerFeedbackFeedResponse;
import com.godavariskitchen.dto.response.DailyOrdersResponse;
import com.godavariskitchen.dto.response.DeliveryPerformanceResponse;
import com.godavariskitchen.dto.response.ExpenseSummaryResponse;
import com.godavariskitchen.dto.response.InventoryAlertResponse;
import com.godavariskitchen.dto.response.KitchenEfficiencyResponse;
import com.godavariskitchen.dto.response.ManagerLoginResponse;
import com.godavariskitchen.dto.response.PeakHoursResponse;
import com.godavariskitchen.dto.response.PendingOrdersResponse;
import com.godavariskitchen.dto.response.ProfitLossResponse;
import com.godavariskitchen.dto.response.RevenueComparisonResponse;
import com.godavariskitchen.dto.response.RevenueTrendsResponse;
import com.godavariskitchen.dto.response.StaffAttendanceShiftResponse;
import com.godavariskitchen.dto.response.SupportTicketListResponse;
import com.godavariskitchen.dto.response.TableOccupancyResponse;
import com.godavariskitchen.dto.response.TopSellingItemsResponse;
import com.godavariskitchen.dto.response.TotalRevenueResponse;
import com.godavariskitchen.entity.DailyExpense;
import com.godavariskitchen.entity.InventoryItem;
import com.godavariskitchen.entity.StaffShiftAttendance;
import com.godavariskitchen.entity.SupportTicket;
import com.godavariskitchen.enums.TicketStatus;
import com.godavariskitchen.service.ManagerDashboardService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/manager")
@RequiredArgsConstructor
public class ManagerDashboardController {

    private final ManagerDashboardService managerDashboardService;

    // #179: Restaurant Manager Login
    @PostMapping("/login")
    public ResponseEntity<ManagerLoginResponse> login(@Valid @RequestBody ManagerLoginRequest request) {
        return ResponseEntity.ok(managerDashboardService.loginManager(request));
    }

    // #180: Daily Orders Count
    @GetMapping("/dashboard/daily-orders")
    public ResponseEntity<DailyOrdersResponse> getDailyOrders(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(managerDashboardService.getDailyOrdersSummary(date));
    }

    // #181: Total Revenue
    @GetMapping("/dashboard/total-revenue")
    public ResponseEntity<TotalRevenueResponse> getTotalRevenue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(managerDashboardService.getTotalRevenueSummary(startDate, endDate));
    }

    // #182: Table Occupancy %
    @GetMapping("/dashboard/table-occupancy")
    public ResponseEntity<TableOccupancyResponse> getTableOccupancy(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(managerDashboardService.getTableOccupancyMetrics(date));
    }

    // #183: Customer Count
    @GetMapping("/dashboard/customer-count")
    public ResponseEntity<CustomerCountResponse> getCustomerCount() {
        return ResponseEntity.ok(managerDashboardService.getCustomerCountMetrics());
    }

    // #184: Pending Orders Count
    @GetMapping("/dashboard/pending-orders")
    public ResponseEntity<PendingOrdersResponse> getPendingOrders() {
        return ResponseEntity.ok(managerDashboardService.getPendingOrdersCount());
    }

    // #185: Average Rating
    @GetMapping("/dashboard/average-rating")
    public ResponseEntity<AverageRatingResponse> getAverageRating() {
        return ResponseEntity.ok(managerDashboardService.getAverageRatingSummary());
    }

    // #186: Daily / Monthly Revenue Trends
    @GetMapping("/analytics/revenue-trends")
    public ResponseEntity<RevenueTrendsResponse> getRevenueTrends(
            @RequestParam(defaultValue = "DAILY") String period,
            @RequestParam(defaultValue = "7") int limit) {
        return ResponseEntity.ok(managerDashboardService.getRevenueTrends(period, limit));
    }

    // #187: Top Selling Items
    @GetMapping("/analytics/top-selling-items")
    public ResponseEntity<TopSellingItemsResponse> getTopSellingItems(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(managerDashboardService.getTopSellingItems(limit));
    }

    // #188: Peak Hours Graph
    @GetMapping("/analytics/peak-hours")
    public ResponseEntity<PeakHoursResponse> getPeakHours(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(managerDashboardService.getPeakHoursAnalytics(date));
    }

    // #189: Staff Attendance & Shift
    @PostMapping("/staff/attendance-shifts")
    public ResponseEntity<StaffShiftAttendance> recordStaffAttendance(
            @Valid @RequestBody StaffShiftRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(managerDashboardService.recordStaffShiftAttendance(request));
    }

    @GetMapping("/staff/attendance-shifts")
    public ResponseEntity<StaffAttendanceShiftResponse> getStaffAttendance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(managerDashboardService.getStaffAttendanceAndShiftSummary(date));
    }

    // #190: Low Stock Inventory Alerts
    @PostMapping("/inventory/alerts")
    public ResponseEntity<InventoryItem> upsertInventoryItem(
            @Valid @RequestBody InventoryStockRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(managerDashboardService.upsertInventoryItem(request));
    }

    @GetMapping("/inventory/alerts")
    public ResponseEntity<InventoryAlertResponse> getLowStockAlerts() {
        return ResponseEntity.ok(managerDashboardService.getLowStockInventoryAlerts());
    }

    // #191: Daily Expense Tracker
    @PostMapping("/expenses")
    public ResponseEntity<DailyExpense> logDailyExpense(
            @Valid @RequestBody DailyExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(managerDashboardService.logDailyExpense(request));
    }

    @GetMapping("/expenses")
    public ResponseEntity<ExpenseSummaryResponse> getDailyExpenses(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(managerDashboardService.getExpensesSummary(startDate, endDate));
    }

    // #192: Profit & Loss Summary
    @GetMapping("/analytics/profit-loss")
    public ResponseEntity<ProfitLossResponse> getProfitAndLoss(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(managerDashboardService.getProfitAndLossSummary(startDate, endDate));
    }

    // #193: Customer Feedback Feed
    @GetMapping("/customers/feedback")
    public ResponseEntity<CustomerFeedbackFeedResponse> getCustomerFeedback(
            @RequestParam(required = false) Integer maxRating,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(managerDashboardService.getCustomerFeedbackFeed(maxRating, limit));
    }

    // #194: Customer Support Tickets
    @PostMapping("/support/tickets")
    public ResponseEntity<SupportTicket> createSupportTicket(
            @Valid @RequestBody SupportTicketRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(managerDashboardService.createSupportTicket(request));
    }

    @GetMapping("/support/tickets")
    public ResponseEntity<SupportTicketListResponse> getSupportTickets(
            @RequestParam(required = false) TicketStatus status) {
        return ResponseEntity.ok(managerDashboardService.getSupportTickets(status));
    }

    @PutMapping("/support/tickets/{ticketId}/status")
    public ResponseEntity<SupportTicket> updateSupportTicketStatus(
            @PathVariable Long ticketId,
            @Valid @RequestBody TicketStatusUpdateRequest request) {
        return ResponseEntity.ok(managerDashboardService.updateSupportTicketStatus(ticketId, request));
    }

    // #195: Delivery Performance
    @GetMapping("/analytics/delivery-performance")
    public ResponseEntity<DeliveryPerformanceResponse> getDeliveryPerformance() {
        return ResponseEntity.ok(managerDashboardService.getDeliveryPerformanceMetrics());
    }

    // #196: Kitchen Efficiency
    @GetMapping("/analytics/kitchen-efficiency")
    public ResponseEntity<KitchenEfficiencyResponse> getKitchenEfficiency() {
        return ResponseEntity.ok(managerDashboardService.getKitchenEfficiencyMetrics());
    }

    // #197: Export Reports (PDF / CSV)
    @GetMapping("/reports/export")
    public ResponseEntity<byte[]> exportReport(
            @RequestParam(defaultValue = "PDF") String format,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        byte[] bytes = managerDashboardService.exportManagerReport(format, startDate, endDate);
        boolean isCsv = "CSV".equalsIgnoreCase(format);

        String filename = isCsv ? "manager_report.csv" : "manager_report.pdf";
        MediaType mediaType = isCsv ? MediaType.parseMediaType("text/csv") : MediaType.APPLICATION_PDF;

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(mediaType)
                .body(bytes);
    }

    // #198: Daily / Weekly / Monthly Revenue Comparison
    @GetMapping("/analytics/revenue-comparison")
    public ResponseEntity<RevenueComparisonResponse> getRevenueComparison(
            @RequestParam(defaultValue = "DAILY") String timeframe) {
        return ResponseEntity.ok(managerDashboardService.getRevenueComparison(timeframe));
    }
}