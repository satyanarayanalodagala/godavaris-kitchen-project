package com.godavariskitchen.service;

import java.time.LocalDate;

import com.godavariskitchen.dto.request.ReportFilterRequest;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse;

public interface ReportsAnalyticsService {

    // #259: Revenue Report
    ReportsAnalyticsResponse getRevenueReport(LocalDate startDate, LocalDate endDate);

    // #260: Daily Sales Report
    ReportsAnalyticsResponse getDailySalesReport(LocalDate date);

    // #261: Weekly Sales Report
    ReportsAnalyticsResponse getWeeklySalesReport(LocalDate weekStartDate);

    // #262: Monthly Sales Report
    ReportsAnalyticsResponse getMonthlySalesReport(int year, int month);

    // #263: Orders Report
    ReportsAnalyticsResponse getOrdersReport(LocalDate startDate, LocalDate endDate, String status);

    // #264: Reservation Report
    ReportsAnalyticsResponse getReservationReport(LocalDate startDate, LocalDate endDate, String status);

    // #265: Payment Report
    ReportsAnalyticsResponse getPaymentReport(LocalDate startDate, LocalDate endDate, String status, String paymentMode);

    // #266: Delivery Report
    ReportsAnalyticsResponse getDeliveryReport(LocalDate startDate, LocalDate endDate, String status);

    // #267: Customer Analytics Report
    ReportsAnalyticsResponse getCustomerAnalytics(LocalDate startDate, LocalDate endDate, Integer topLimit);

    // #268: Best Selling Food
    ReportsAnalyticsResponse getBestSellingFood(LocalDate startDate, LocalDate endDate, Integer limit);

    // #269: Worst Selling Food
    ReportsAnalyticsResponse getWorstSellingFood(LocalDate startDate, LocalDate endDate, Integer limit);

    // #270: Peak Hours Report
    ReportsAnalyticsResponse getPeakHoursReport(LocalDate startDate, LocalDate endDate);

    // #271: Repeat Customers Report
    ReportsAnalyticsResponse getRepeatCustomersReport(LocalDate startDate, LocalDate endDate, Integer topLimit);

    // #272: Dashboard Charts
    ReportsAnalyticsResponse getDashboardCharts(LocalDate startDate, LocalDate endDate);

    // #273: Export PDF (supports REVENUE, SALES, ORDERS, RESERVATIONS, PAYMENTS, DELIVERIES, CUSTOMERS, MENU)
    byte[] exportReportPdf(String reportType, LocalDate startDate, LocalDate endDate);

    // #274: Export Excel (.xlsx)
    byte[] exportReportExcel(String reportType, LocalDate startDate, LocalDate endDate);

    // #275 & #276: Filtered & Custom Reports
    ReportsAnalyticsResponse getFilteredReport(ReportFilterRequest request);

    ReportsAnalyticsResponse generateCustomReport(ReportFilterRequest request);
}