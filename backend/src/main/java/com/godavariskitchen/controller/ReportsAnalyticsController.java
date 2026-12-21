package com.godavariskitchen.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.ReportFilterRequest;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse;
import com.godavariskitchen.service.ReportsAnalyticsService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
public class ReportsAnalyticsController {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");

    private final ReportsAnalyticsService reportsAnalyticsService;

    // #259: Revenue Report
    @GetMapping("/revenue")
    public ResponseEntity<ReportsAnalyticsResponse> getRevenueReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(reportsAnalyticsService.getRevenueReport(startDate, endDate));
    }

    // #260: Daily Sales Report
    @GetMapping("/sales/daily")
    public ResponseEntity<ReportsAnalyticsResponse> getDailySalesReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate target = date != null ? date : LocalDate.now(IST_ZONE);
        return ResponseEntity.ok(reportsAnalyticsService.getDailySalesReport(target));
    }

    // #261: Weekly Sales Report
    @GetMapping("/sales/weekly")
    public ResponseEntity<ReportsAnalyticsResponse> getWeeklySalesReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStartDate) {
        LocalDate target = weekStartDate != null ? weekStartDate : LocalDate.now(IST_ZONE);
        return ResponseEntity.ok(reportsAnalyticsService.getWeeklySalesReport(target));
    }

    // #262: Monthly Sales Report
    @GetMapping("/sales/monthly")
    public ResponseEntity<ReportsAnalyticsResponse> getMonthlySalesReport(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        LocalDate now = LocalDate.now(IST_ZONE);
        int y = year != null ? year : now.getYear();
        int m = month != null ? month : now.getMonthValue();
        return ResponseEntity.ok(reportsAnalyticsService.getMonthlySalesReport(y, m));
    }

    // #263: Orders Report
    @GetMapping("/orders")
    public ResponseEntity<ReportsAnalyticsResponse> getOrdersReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(reportsAnalyticsService.getOrdersReport(startDate, endDate, status));
    }

    // #264: Reservation Report
    @GetMapping("/reservations")
    public ResponseEntity<ReportsAnalyticsResponse> getReservationReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(reportsAnalyticsService.getReservationReport(startDate, endDate, status));
    }

    // #265: Payment Report
    @GetMapping("/payments")
    public ResponseEntity<ReportsAnalyticsResponse> getPaymentReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String paymentMode) {
        return ResponseEntity.ok(reportsAnalyticsService.getPaymentReport(startDate, endDate, status, paymentMode));
    }

    // #266: Delivery Report
    @GetMapping("/deliveries")
    public ResponseEntity<ReportsAnalyticsResponse> getDeliveryReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(reportsAnalyticsService.getDeliveryReport(startDate, endDate, status));
    }

    // #267: Customer Analytics Report
    @GetMapping("/customers")
    public ResponseEntity<ReportsAnalyticsResponse> getCustomerAnalytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer topLimit) {
        return ResponseEntity.ok(reportsAnalyticsService.getCustomerAnalytics(startDate, endDate, topLimit));
    }

    // #268: Best Selling Food
    @GetMapping("/menu/best-selling")
    public ResponseEntity<ReportsAnalyticsResponse> getBestSellingFood(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(reportsAnalyticsService.getBestSellingFood(startDate, endDate, limit));
    }

    // #269: Worst Selling Food
    @GetMapping("/menu/worst-selling")
    public ResponseEntity<ReportsAnalyticsResponse> getWorstSellingFood(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(reportsAnalyticsService.getWorstSellingFood(startDate, endDate, limit));
    }

    // #270: Peak Hours Report
    @GetMapping("/peak-hours")
    public ResponseEntity<ReportsAnalyticsResponse> getPeakHoursReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(reportsAnalyticsService.getPeakHoursReport(startDate, endDate));
    }

    // #271: Repeat Customers Report
    @GetMapping("/customers/repeat")
    public ResponseEntity<ReportsAnalyticsResponse> getRepeatCustomersReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer topLimit) {
        return ResponseEntity.ok(reportsAnalyticsService.getRepeatCustomersReport(startDate, endDate, topLimit));
    }

    // #272: Dashboard Charts
    @GetMapping("/dashboard-charts")
    public ResponseEntity<ReportsAnalyticsResponse> getDashboardCharts(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(reportsAnalyticsService.getDashboardCharts(startDate, endDate));
    }

    // #273: Export PDF
    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportReportPdf(
            @RequestParam(defaultValue = "REVENUE") String reportType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        byte[] pdfBytes = reportsAnalyticsService.exportReportPdf(reportType, startDate, endDate);
        String safeName = reportType.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeName + "_report.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdfBytes.length)
                .body(pdfBytes);
    }

    // #274: Export Excel (.xlsx)
    @GetMapping("/export/excel")
    public ResponseEntity<byte[]> exportReportExcel(
            @RequestParam(defaultValue = "REVENUE") String reportType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        byte[] excelBytes = reportsAnalyticsService.exportReportExcel(reportType, startDate, endDate);
        String safeName = reportType.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeName + "_report.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .contentLength(excelBytes.length)
                .body(excelBytes);
    }

    // #275: Date & Multi-Criteria Filtered Report
    @PostMapping("/filter")
    public ResponseEntity<ReportsAnalyticsResponse> getFilteredReport(
            @RequestBody(required = false) ReportFilterRequest request) {
        return ResponseEntity.ok(reportsAnalyticsService.getFilteredReport(request));
    }

    // #276: Custom Report Builder
    @PostMapping("/custom")
    public ResponseEntity<ReportsAnalyticsResponse> generateCustomReport(
            @RequestBody(required = false) ReportFilterRequest request) {
        return ResponseEntity.ok(reportsAnalyticsService.generateCustomReport(request));
    }
}