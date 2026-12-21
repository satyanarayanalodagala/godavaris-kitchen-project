package com.godavariskitchen.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportsAnalyticsResponse {

    private String reportType;
    private LocalDate startDate;
    private LocalDate endDate;
    private String groupBy;
    private List<String> includedMetrics;

    private RevenueSummaryResponse revenueSummary;
    private List<SalesPointResponse> salesBreakdown;
    private OrdersReportResponse ordersReport;
    private ReservationReportResponse reservationReport;
    private PaymentReportResponse paymentReport;
    private DeliveryReportResponse deliveryReport;
    private CustomerAnalyticsResponse customerAnalytics;
    private List<FoodItemPerformanceResponse> bestSellingFood;
    private List<FoodItemPerformanceResponse> worstSellingFood;
    private List<HourlyPeakResponse> peakHours;
    private DashboardChartsResponse dashboardCharts;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevenueSummaryResponse {
        private BigDecimal totalGrossRevenue;
        private BigDecimal totalNetRevenue;
        private BigDecimal totalTaxableAmount;
        private BigDecimal totalCgst;
        private BigDecimal totalSgst;
        private BigDecimal totalRefunds;
        private Long totalOrders;
        private BigDecimal averageOrderValue;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SalesPointResponse {
        private String periodLabel;
        private LocalDate periodStart;
        private LocalDate periodEnd;
        private BigDecimal grossRevenue;
        private BigDecimal netRevenue;
        private BigDecimal taxCollected;
        private BigDecimal refundsTotal;
        private Long orderCount;
        private BigDecimal averageOrderValue;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrdersReportResponse {
        private Long totalOrders;
        private BigDecimal totalOrderValue;
        private Map<String, Long> countByStatus;
        private Map<String, BigDecimal> revenueByStatus;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReservationReportResponse {
        private Long totalReservations;
        private Long totalGuests;
        private double averagePartySize;
        private Map<String, Long> countByStatus;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentReportResponse {
        private Long totalTransactions;
        private BigDecimal totalAmountPaid;
        private BigDecimal totalBalanceDue;
        private BigDecimal totalRefunded;
        private Map<String, Long> countByStatus;
        private Map<String, BigDecimal> amountByPaymentMode;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeliveryReportResponse {
        private Long totalDeliveries;
        private BigDecimal totalOrderSubtotal;
        private BigDecimal totalDeliveryFees;
        private double averageDeliveryDistanceKm;
        private Map<String, Long> countByStatus;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FoodItemPerformanceResponse {
        private Long menuItemId;
        private String itemName;
        private String category;
        private Long unitsSold;
        private BigDecimal revenueGenerated;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HourlyPeakResponse {
        private int hourOfDay;
        private String hourWindow;
        private Long orderCount;
        private BigDecimal revenue;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RepeatCustomerResponse {
        private Long customerId;
        private String customerName;
        private String customerPhone;
        private Long orderCount;
        private BigDecimal totalSpent;
        private LocalDateTime lastOrderAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerAnalyticsResponse {
        private Long uniqueCustomers;
        private Long repeatCustomerCount;
        private Long oneTimeCustomerCount;
        private double repeatCustomerRatePercent;
        private List<RepeatCustomerResponse> topRepeatCustomers;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChartSeriesResponse {
        private String chartKey;
        private String title;
        private String chartType;
        private List<String> labels;
        private List<BigDecimal> values;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DashboardChartsResponse {
        private BigDecimal headlineRevenue;
        private Long headlineOrders;
        private Long headlineReservations;
        private Long headlineDeliveries;
        private List<ChartSeriesResponse> charts;
    }
}