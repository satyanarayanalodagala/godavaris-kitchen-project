package com.godavariskitchen.service;

import java.time.LocalDate;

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

public interface ManagerDashboardService {

    // #179: Restaurant Manager Login
    ManagerLoginResponse loginManager(ManagerLoginRequest request);

    // #180: Daily Orders Count
    DailyOrdersResponse getDailyOrdersSummary(LocalDate date);

    // #181: Total Revenue
    TotalRevenueResponse getTotalRevenueSummary(LocalDate startDate, LocalDate endDate);

    // #182: Table Occupancy %
    TableOccupancyResponse getTableOccupancyMetrics(LocalDate date);

    // #183: Customer Count
    CustomerCountResponse getCustomerCountMetrics();

    // #184: Pending Orders Count
    PendingOrdersResponse getPendingOrdersCount();

    // #185: Average Rating
    AverageRatingResponse getAverageRatingSummary();

    // #186: Daily / Monthly Revenue Trends
    RevenueTrendsResponse getRevenueTrends(String period, int limit);

    // #187: Top Selling Items
    TopSellingItemsResponse getTopSellingItems(int limit);

    // #188: Peak Hours Graph
    PeakHoursResponse getPeakHoursAnalytics(LocalDate date);

    // #189: Staff Attendance & Shift
    StaffShiftAttendance recordStaffShiftAttendance(StaffShiftRequest request);

    StaffAttendanceShiftResponse getStaffAttendanceAndShiftSummary(LocalDate date);

    // #190: Low Stock Inventory Alerts
    InventoryItem upsertInventoryItem(InventoryStockRequest request);

    InventoryAlertResponse getLowStockInventoryAlerts();

    // #191: Daily Expense Tracker
    DailyExpense logDailyExpense(DailyExpenseRequest request);

    ExpenseSummaryResponse getExpensesSummary(LocalDate startDate, LocalDate endDate);

    // #192: Profit & Loss Summary
    ProfitLossResponse getProfitAndLossSummary(LocalDate startDate, LocalDate endDate);

    // #193: Customer Feedback Feed
    CustomerFeedbackFeedResponse getCustomerFeedbackFeed(Integer maxRating, int limit);

    // #194: Customer Support Tickets
    SupportTicket createSupportTicket(SupportTicketRequest request);

    SupportTicketListResponse getSupportTickets(TicketStatus status);

    SupportTicket updateSupportTicketStatus(Long ticketId, TicketStatusUpdateRequest request);

    // #195: Delivery Performance
    DeliveryPerformanceResponse getDeliveryPerformanceMetrics();

    // #196: Kitchen Efficiency
    KitchenEfficiencyResponse getKitchenEfficiencyMetrics();

    // #197: Export Reports (PDF / CSV)
    byte[] exportManagerReport(String format, LocalDate startDate, LocalDate endDate);

    // #198: Daily / Weekly / Monthly Revenue Comparison
    RevenueComparisonResponse getRevenueComparison(String timeframe);
}