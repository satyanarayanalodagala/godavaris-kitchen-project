package com.godavariskitchen.dto.request;

import java.time.LocalDate;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportFilterRequest {

    private LocalDate startDate;
    private LocalDate endDate;
    private String groupBy;               // DAY, WEEK, MONTH, HOUR
    private List<String> metrics;         // REVENUE, SALES, ORDERS, RESERVATIONS, PAYMENTS, DELIVERIES, CUSTOMERS, BEST_SELLING, WORST_SELLING, PEAK_HOURS, REPEAT_CUSTOMERS
    private String orderStatus;
    private String paymentMode;
    private String reservationStatus;
    private String deliveryStatus;
    private Integer topLimit;
}