package com.godavariskitchen.service.impl;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.ReportFilterRequest;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.ChartSeriesResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.CustomerAnalyticsResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.DashboardChartsResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.DeliveryReportResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.FoodItemPerformanceResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.HourlyPeakResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.OrdersReportResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.PaymentReportResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.RepeatCustomerResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.ReservationReportResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.RevenueSummaryResponse;
import com.godavariskitchen.dto.response.ReportsAnalyticsResponse.SalesPointResponse;
import com.godavariskitchen.entity.HomeDelivery;
import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.entity.OrderItem;
import com.godavariskitchen.entity.OrderOnline;
import com.godavariskitchen.entity.PaymentTransaction;
import com.godavariskitchen.entity.Reservation;
import com.godavariskitchen.repository.HomeDeliveryRepository;
import com.godavariskitchen.repository.MenuRepository;
import com.godavariskitchen.repository.OrderItemRepository;
import com.godavariskitchen.repository.OrderOnlineRepository;
import com.godavariskitchen.repository.PaymentTransactionRepository;
import com.godavariskitchen.repository.ReservationRepository;
import com.godavariskitchen.service.ReportsAnalyticsService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ReportsAnalyticsServiceImpl implements ReportsAnalyticsService {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final OrderOnlineRepository orderOnlineRepository;
    private final OrderItemRepository orderItemRepository;
    private final MenuRepository menuRepository;
    private final ReservationRepository reservationRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final HomeDeliveryRepository homeDeliveryRepository;

    @Override
    public ReportsAnalyticsResponse getRevenueReport(LocalDate startDate, LocalDate endDate) {
        LocalDate[] range = normalizeDateRange(startDate, endDate);
        List<PaymentTransaction> payments = filterPaymentsInRange(range[0], range[1], null, null);
        List<OrderOnline> orders = filterOrdersInRange(range[0], range[1], null);

        RevenueSummaryResponse summary = buildRevenueSummary(payments, orders);
        List<SalesPointResponse> breakdown = buildSalesBreakdown(payments, orders, range[0], range[1], "DAY");

        return ReportsAnalyticsResponse.builder()
                .reportType("REVENUE_REPORT")
                .startDate(range[0])
                .endDate(range[1])
                .groupBy("DAY")
                .revenueSummary(summary)
                .salesBreakdown(breakdown)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getDailySalesReport(LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now(IST_ZONE);
        List<PaymentTransaction> payments = filterPaymentsInRange(targetDate, targetDate, null, null);
        List<OrderOnline> orders = filterOrdersInRange(targetDate, targetDate, null);

        RevenueSummaryResponse summary = buildRevenueSummary(payments, orders);
        List<SalesPointResponse> breakdown = buildSalesBreakdown(payments, orders, targetDate, targetDate, "DAY");

        return ReportsAnalyticsResponse.builder()
                .reportType("DAILY_SALES")
                .startDate(targetDate)
                .endDate(targetDate)
                .groupBy("DAY")
                .revenueSummary(summary)
                .salesBreakdown(breakdown)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getWeeklySalesReport(LocalDate weekStartDate) {
        LocalDate anchor = weekStartDate != null ? weekStartDate : LocalDate.now(IST_ZONE);
        LocalDate weekStart = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);

        List<PaymentTransaction> payments = filterPaymentsInRange(weekStart, weekEnd, null, null);
        List<OrderOnline> orders = filterOrdersInRange(weekStart, weekEnd, null);

        RevenueSummaryResponse summary = buildRevenueSummary(payments, orders);
        List<SalesPointResponse> breakdown = buildSalesBreakdown(payments, orders, weekStart, weekEnd, "DAY");

        return ReportsAnalyticsResponse.builder()
                .reportType("WEEKLY_SALES")
                .startDate(weekStart)
                .endDate(weekEnd)
                .groupBy("DAY")
                .revenueSummary(summary)
                .salesBreakdown(breakdown)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getMonthlySalesReport(int year, int month) {
        int validYear = year > 0 ? year : LocalDate.now(IST_ZONE).getYear();
        int validMonth = (month >= 1 && month <= 12) ? month : LocalDate.now(IST_ZONE).getMonthValue();
        YearMonth ym = YearMonth.of(validYear, validMonth);
        LocalDate monthStart = ym.atDay(1);
        LocalDate monthEnd = ym.atEndOfMonth();

        List<PaymentTransaction> payments = filterPaymentsInRange(monthStart, monthEnd, null, null);
        List<OrderOnline> orders = filterOrdersInRange(monthStart, monthEnd, null);

        RevenueSummaryResponse summary = buildRevenueSummary(payments, orders);
        List<SalesPointResponse> breakdown = buildSalesBreakdown(payments, orders, monthStart, monthEnd, "WEEK");

        return ReportsAnalyticsResponse.builder()
                .reportType("MONTHLY_SALES")
                .startDate(monthStart)
                .endDate(monthEnd)
                .groupBy("WEEK")
                .revenueSummary(summary)
                .salesBreakdown(breakdown)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getOrdersReport(LocalDate startDate, LocalDate endDate, String status) {
        LocalDate[] range = normalizeDateRange(startDate, endDate);
        List<OrderOnline> orders = filterOrdersInRange(range[0], range[1], status);

        Map<String, Long> countByStatus = new LinkedHashMap<>();
        Map<String, BigDecimal> revenueByStatus = new LinkedHashMap<>();
        BigDecimal totalValue = BigDecimal.ZERO;

        for (OrderOnline order : orders) {
            String st = safeStatus(readEnumOrString(order, "getStatus", "UNKNOWN"));
            BigDecimal amt = readBigDecimal(order, "getTotalAmount", "getGrandTotal", "getAmount");
            totalValue = totalValue.add(amt);
            countByStatus.merge(st, 1L, Long::sum);
            revenueByStatus.merge(st, amt, BigDecimal::add);
        }

        OrdersReportResponse ordersReport = OrdersReportResponse.builder()
                .totalOrders((long) orders.size())
                .totalOrderValue(scaleMoney(totalValue))
                .countByStatus(countByStatus)
                .revenueByStatus(scaleMapValues(revenueByStatus))
                .build();

        return ReportsAnalyticsResponse.builder()
                .reportType("ORDERS_REPORT")
                .startDate(range[0])
                .endDate(range[1])
                .ordersReport(ordersReport)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getReservationReport(LocalDate startDate, LocalDate endDate, String status) {
        LocalDate[] range = normalizeDateRange(startDate, endDate);
        List<Reservation> reservations = filterReservationsInRange(range[0], range[1], status);

        long totalGuests = 0L;
        Map<String, Long> countByStatus = new LinkedHashMap<>();

        for (Reservation res : reservations) {
            Integer guests = res.getNumberOfGuests();
            if (guests != null && guests > 0) {
                totalGuests += guests;
            }
            String st = res.getStatus() != null ? res.getStatus().name() : "UNKNOWN";
            countByStatus.merge(st, 1L, Long::sum);
        }

        double avgParty = reservations.isEmpty()
                ? 0.0
                : Math.round((totalGuests * 100.0 / reservations.size())) / 100.0;

        ReservationReportResponse report = ReservationReportResponse.builder()
                .totalReservations((long) reservations.size())
                .totalGuests(totalGuests)
                .averagePartySize(avgParty)
                .countByStatus(countByStatus)
                .build();

        return ReportsAnalyticsResponse.builder()
                .reportType("RESERVATION_REPORT")
                .startDate(range[0])
                .endDate(range[1])
                .reservationReport(report)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getPaymentReport(
            LocalDate startDate, LocalDate endDate, String status, String paymentMode) {
        LocalDate[] range = normalizeDateRange(startDate, endDate);
        List<PaymentTransaction> payments = filterPaymentsInRange(range[0], range[1], status, paymentMode);

        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal totalDue = BigDecimal.ZERO;
        BigDecimal totalRefunded = BigDecimal.ZERO;
        Map<String, Long> countByStatus = new LinkedHashMap<>();
        Map<String, BigDecimal> amountByMode = new LinkedHashMap<>();

        for (PaymentTransaction p : payments) {
            BigDecimal paid = safeDecimal(p.getAmountPaid());
            BigDecimal due = safeDecimal(p.getBalanceDue());
            BigDecimal refunded = safeDecimal(p.getTotalRefundedAmount());

            totalPaid = totalPaid.add(paid);
            totalDue = totalDue.add(due);
            totalRefunded = totalRefunded.add(refunded);

            String st = p.getStatus() != null ? p.getStatus().name() : "UNKNOWN";
            countByStatus.merge(st, 1L, Long::sum);
            paymentAmountsByMode(p).forEach((mode, amount) -> {
                if (paymentMode == null || paymentMode.isBlank() || mode.equalsIgnoreCase(paymentMode.trim())) {
                    amountByMode.merge(mode, amount, BigDecimal::add);
                }
            });
        }

        PaymentReportResponse report = PaymentReportResponse.builder()
                .totalTransactions((long) payments.size())
                .totalAmountPaid(scaleMoney(totalPaid))
                .totalBalanceDue(scaleMoney(totalDue))
                .totalRefunded(scaleMoney(totalRefunded))
                .countByStatus(countByStatus)
                .amountByPaymentMode(scaleMapValues(amountByMode))
                .build();

        return ReportsAnalyticsResponse.builder()
                .reportType("PAYMENT_REPORT")
                .startDate(range[0])
                .endDate(range[1])
                .paymentReport(report)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getDeliveryReport(LocalDate startDate, LocalDate endDate, String status) {
        LocalDate[] range = normalizeDateRange(startDate, endDate);
        List<HomeDelivery> deliveries = filterDeliveriesInRange(range[0], range[1], status);

        BigDecimal subtotalSum = BigDecimal.ZERO;
        BigDecimal feeSum = BigDecimal.ZERO;
        double distanceSum = 0.0;
        int distanceCount = 0;
        Map<String, Long> countByStatus = new LinkedHashMap<>();

        for (HomeDelivery d : deliveries) {
            subtotalSum = subtotalSum.add(readBigDecimal(d, "getOrderSubtotal", "getSubtotal", "getOrderAmount"));
            feeSum = feeSum.add(readBigDecimal(d, "getDeliveryFee", "getDeliveryCharge"));

            Double dist = readDouble(d, "getDistanceKm", "getDeliveryDistanceKm");
            if (dist != null && dist > 0) {
                distanceSum += dist;
                distanceCount++;
            }

            String st = safeStatus(readEnumOrString(d, "getStatus", "getDeliveryStatus", "UNKNOWN"));
            countByStatus.merge(st, 1L, Long::sum);
        }

        double avgDist = distanceCount == 0
                ? 0.0
                : Math.round((distanceSum * 100.0 / distanceCount)) / 100.0;

        DeliveryReportResponse report = DeliveryReportResponse.builder()
                .totalDeliveries((long) deliveries.size())
                .totalOrderSubtotal(scaleMoney(subtotalSum))
                .totalDeliveryFees(scaleMoney(feeSum))
                .averageDeliveryDistanceKm(avgDist)
                .countByStatus(countByStatus)
                .build();

        return ReportsAnalyticsResponse.builder()
                .reportType("DELIVERY_REPORT")
                .startDate(range[0])
                .endDate(range[1])
                .deliveryReport(report)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getCustomerAnalytics(LocalDate startDate, LocalDate endDate, Integer topLimit) {
        LocalDate[] range = normalizeDateRange(startDate, endDate);
        CustomerAnalyticsResponse analytics = computeCustomerAnalytics(range[0], range[1], topLimit);

        return ReportsAnalyticsResponse.builder()
                .reportType("CUSTOMER_ANALYTICS")
                .startDate(range[0])
                .endDate(range[1])
                .customerAnalytics(analytics)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getRepeatCustomersReport(LocalDate startDate, LocalDate endDate, Integer topLimit) {
        LocalDate[] range = normalizeDateRange(startDate, endDate);
        CustomerAnalyticsResponse analytics = computeCustomerAnalytics(range[0], range[1], topLimit);

        return ReportsAnalyticsResponse.builder()
                .reportType("REPEAT_CUSTOMERS")
                .startDate(range[0])
                .endDate(range[1])
                .customerAnalytics(analytics)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getBestSellingFood(LocalDate startDate, LocalDate endDate, Integer limit) {
        LocalDate[] range = normalizeDateRange(startDate, endDate);
        int maxItems = (limit != null && limit > 0) ? limit : 10;

        List<FoodItemPerformanceResponse> ranked = computeFoodPerformance(range[0], range[1]);
        List<FoodItemPerformanceResponse> topBest = ranked.stream()
                .sorted(Comparator.comparing(FoodItemPerformanceResponse::getUnitsSold).reversed()
                        .thenComparing(FoodItemPerformanceResponse::getRevenueGenerated, Comparator.reverseOrder()))
                .limit(maxItems)
                .toList();

        return ReportsAnalyticsResponse.builder()
                .reportType("BEST_SELLING_FOOD")
                .startDate(range[0])
                .endDate(range[1])
                .bestSellingFood(topBest)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getWorstSellingFood(LocalDate startDate, LocalDate endDate, Integer limit) {
        LocalDate[] range = normalizeDateRange(startDate, endDate);
        int maxItems = (limit != null && limit > 0) ? limit : 10;

        List<FoodItemPerformanceResponse> ranked = computeFoodPerformance(range[0], range[1]);
        List<FoodItemPerformanceResponse> bottomWorst = ranked.stream()
                .sorted(Comparator.comparing(FoodItemPerformanceResponse::getUnitsSold)
                        .thenComparing(FoodItemPerformanceResponse::getRevenueGenerated))
                .limit(maxItems)
                .toList();

        return ReportsAnalyticsResponse.builder()
                .reportType("WORST_SELLING_FOOD")
                .startDate(range[0])
                .endDate(range[1])
                .worstSellingFood(bottomWorst)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getPeakHoursReport(LocalDate startDate, LocalDate endDate) {
        LocalDate[] range = normalizeDateRange(startDate, endDate);
        List<OrderOnline> orders = filterOrdersInRange(range[0], range[1], null);

        long[] hourCounts = new long[24];
        BigDecimal[] hourRevenue = new BigDecimal[24];
        for (int h = 0; h < 24; h++) {
            hourRevenue[h] = BigDecimal.ZERO;
        }

        for (OrderOnline order : orders) {
            LocalDateTime dt = readLocalDateTime(order, "getCreatedAt", "getOrderTime");
            if (dt != null) {
                int hour = dt.atZone(IST_ZONE).getHour();
                hourCounts[hour]++;
                hourRevenue[hour] = hourRevenue[hour].add(readBigDecimal(order, "getTotalAmount", "getGrandTotal", "getAmount"));
            }
        }

        List<HourlyPeakResponse> hourlyList = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            String window = String.format(Locale.ROOT, "%02d:00 - %02d:00", h, (h + 1) % 24);
            hourlyList.add(HourlyPeakResponse.builder()
                    .hourOfDay(h)
                    .hourWindow(window)
                    .orderCount(hourCounts[h])
                    .revenue(scaleMoney(hourRevenue[h]))
                    .build());
        }

        List<HourlyPeakResponse> sortedByBusy = hourlyList.stream()
                .sorted(Comparator.comparing(HourlyPeakResponse::getOrderCount).reversed()
                        .thenComparing(HourlyPeakResponse::getRevenue, Comparator.reverseOrder())
                        .thenComparingInt(HourlyPeakResponse::getHourOfDay))
                .toList();

        return ReportsAnalyticsResponse.builder()
                .reportType("PEAK_HOURS")
                .startDate(range[0])
                .endDate(range[1])
                .peakHours(sortedByBusy)
                .build();
    }

    @Override
    public ReportsAnalyticsResponse getDashboardCharts(LocalDate startDate, LocalDate endDate) {
        LocalDate[] range = normalizeDateRange(startDate, endDate);

        List<PaymentTransaction> payments = filterPaymentsInRange(range[0], range[1], null, null);
        List<OrderOnline> orders = filterOrdersInRange(range[0], range[1], null);
        List<Reservation> reservations = filterReservationsInRange(range[0], range[1], null);
        List<HomeDelivery> deliveries = filterDeliveriesInRange(range[0], range[1], null);

        RevenueSummaryResponse rev = buildRevenueSummary(payments, orders);
        List<SalesPointResponse> dailyPoints = buildSalesBreakdown(payments, orders, range[0], range[1], "DAY");

        ChartSeriesResponse revenueTrendChart = ChartSeriesResponse.builder()
                .chartKey("revenue_trend")
                .title("Revenue Trend (INR)")
                .chartType("LINE")
                .labels(dailyPoints.stream().map(SalesPointResponse::getPeriodLabel).toList())
                .values(dailyPoints.stream().map(SalesPointResponse::getGrossRevenue).toList())
                .build();

        ChartSeriesResponse ordersTrendChart = ChartSeriesResponse.builder()
                .chartKey("orders_trend")
                .title("Orders Volume")
                .chartType("BAR")
                .labels(dailyPoints.stream().map(SalesPointResponse::getPeriodLabel).toList())
                .values(dailyPoints.stream().map(p -> BigDecimal.valueOf(p.getOrderCount())).toList())
                .build();

        Map<String, BigDecimal> modeMap = new LinkedHashMap<>();
        for (PaymentTransaction p : payments) {
            paymentAmountsByMode(p).forEach((mode, amount) -> modeMap.merge(mode, amount, BigDecimal::add));
        }

        ChartSeriesResponse paymentModeChart = ChartSeriesResponse.builder()
                .chartKey("payment_modes")
                .title("Revenue by Payment Mode")
                .chartType("DOUGHNUT")
                .labels(new ArrayList<>(modeMap.keySet()))
                .values(modeMap.values().stream().map(this::scaleMoney).toList())
                .build();

        DashboardChartsResponse chartsDto = DashboardChartsResponse.builder()
                .headlineRevenue(rev.getTotalGrossRevenue())
                .headlineOrders((long) orders.size())
                .headlineReservations((long) reservations.size())
                .headlineDeliveries((long) deliveries.size())
                .charts(List.of(revenueTrendChart, ordersTrendChart, paymentModeChart))
                .build();

        return ReportsAnalyticsResponse.builder()
                .reportType("DASHBOARD_CHARTS")
                .startDate(range[0])
                .endDate(range[1])
                .revenueSummary(rev)
                .dashboardCharts(chartsDto)
                .build();
    }

    @Override
    public byte[] exportReportPdf(String reportType, LocalDate startDate, LocalDate endDate) {
        String normalizedType = (reportType == null || reportType.isBlank())
                ? "REVENUE"
                : reportType.trim().toUpperCase(Locale.ROOT);
        LocalDate[] range = normalizeDateRange(startDate, endDate);

        ReportsAnalyticsResponse data = switch (normalizedType) {
            case "ORDERS", "ORDERS_REPORT", "RESERVATIONS", "RESERVATION_REPORT",
                    "DELIVERIES", "DELIVERY_REPORT", "CUSTOMERS", "CUSTOMER_ANALYTICS",
                    "REPEAT_CUSTOMERS", "PEAK_HOURS" -> loadStructuredReport(normalizedType, range);
            case "PAYMENTS" -> getPaymentReport(range[0], range[1], null, null);
            case "MENU", "BEST_SELLING", "BEST_SELLING_FOOD" -> getBestSellingFood(range[0], range[1], 10);
            case "REVENUE", "DAILY_SALES", "WEEKLY_SALES", "MONTHLY_SALES" ->
                    loadSalesExportData(normalizedType, range);
            default -> getRevenueReport(range[0], range[1]);
        };

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            org.openpdf.text.Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            org.openpdf.text.Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10);
            org.openpdf.text.Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            org.openpdf.text.Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9);

            Paragraph title = new Paragraph("Godavari's Kitchen - " + normalizedType + " Report", titleFont);
            title.setSpacingAfter(4f);
            document.add(title);

            boolean salesReport = isSalesExport(normalizedType);
            LocalDate reportStart = salesReport ? data.getStartDate() : range[0];
            LocalDate reportEnd = salesReport ? data.getEndDate() : range[1];
            Paragraph period = new Paragraph(
                    "Period: " + reportStart.format(DATE_FMT) + " to " + reportEnd.format(DATE_FMT) + " (IST)",
                    subFont);
            period.setSpacingAfter(12f);
            document.add(period);

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100f);
            table.setSpacingBefore(4f);

            addPdfHeader(table, "Metric", headFont);
            addPdfHeader(table, "Value", headFont);

            if (isBestSellingExport(normalizedType)) {
                PdfPTable foodTable = new PdfPTable(new float[]{2.5f, 2f, 1f, 1.5f});
                foodTable.setWidthPercentage(100f);
                for (String header : new String[]{"Dish Name", "Category", "Units Sold", "Revenue (INR)"}) {
                    addPdfHeader(foodTable, header, headFont);
                }
                foodTable.setHeaderRows(1);
                List<FoodItemPerformanceResponse> items = data.getBestSellingFood();
                if (items == null || items.isEmpty()) {
                    PdfPCell empty = new PdfPCell(new Phrase("No records for selected range", cellFont));
                    empty.setColspan(4);
                    foodTable.addCell(empty);
                } else {
                    for (FoodItemPerformanceResponse item : items) {
                        foodTable.addCell(new Phrase(Objects.toString(item.getItemName(), ""), cellFont));
                        foodTable.addCell(new Phrase(Objects.toString(item.getCategory(), ""), cellFont));
                        foodTable.addCell(new Phrase(Objects.toString(item.getUnitsSold(), "0"), cellFont));
                        foodTable.addCell(new Phrase(scaleMoney(item.getRevenueGenerated()).toPlainString(), cellFont));
                    }
                }
                document.add(foodTable);
            } else if (isStructuredExport(normalizedType)) {
                for (ReportExportTable section : structuredExportTables(data)) {
                    Paragraph heading = new Paragraph(section.title(), headFont);
                    heading.setSpacingBefore(12f);
                    heading.setSpacingAfter(6f);
                    document.add(heading);
                    PdfPTable sectionTable = new PdfPTable(section.headers().size());
                    sectionTable.setWidthPercentage(100f);
                    for (String header : section.headers()) {
                        addPdfHeader(sectionTable, header, headFont);
                    }
                    sectionTable.setHeaderRows(1);
                    if (section.rows().isEmpty()) {
                        PdfPCell empty = new PdfPCell(new Phrase("No records for selected range", cellFont));
                        empty.setColspan(section.headers().size());
                        sectionTable.addCell(empty);
                    } else {
                        for (List<Object> row : section.rows()) {
                            for (Object value : row) {
                                sectionTable.addCell(new Phrase(Objects.toString(value, ""), cellFont));
                            }
                        }
                    }
                    document.add(sectionTable);
                }
            } else {
                populatePdfRows(table, data, cellFont);
                document.add(table);
            }

            if (salesReport) {
                addSalesPdfBreakdown(document, data, headFont, cellFont);
            }

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            log.error("Failed generating PDF report for type {}", normalizedType, ex);
            throw new IllegalStateException("Unable to generate PDF report: " + ex.getMessage(), ex);
        }
    }

    @Override
    public byte[] exportReportExcel(String reportType, LocalDate startDate, LocalDate endDate) {
        String normalizedType = (reportType == null || reportType.isBlank())
                ? "REVENUE"
                : reportType.trim().toUpperCase(Locale.ROOT);
        LocalDate[] range = normalizeDateRange(startDate, endDate);

        if (isBestSellingExport(normalizedType)) {
            return exportBestSellingExcel(getBestSellingFood(range[0], range[1], 10));
        }

        if (isStructuredExport(normalizedType)) {
            return exportStructuredExcel(loadStructuredReport(normalizedType, range));
        }

        // Payment reconciliation must export the same data as the dashboard.
        if ("PAYMENTS".equals(normalizedType)) {
            PaymentReportResponse paymentReport = getPaymentReport(
                    range[0], range[1], null, null).getPaymentReport();
            return exportPaymentReportExcel(paymentReport, range[0], range[1]);
        }

        if (isSalesExport(normalizedType)) {
            return exportSalesReportExcel(normalizedType, loadSalesExportData(normalizedType, range));
        }

        ReportsAnalyticsResponse revenueData = getRevenueReport(range[0], range[1]);
        ReportsAnalyticsResponse ordersData = getOrdersReport(range[0], range[1], null);
        ReportsAnalyticsResponse paymentsData = getPaymentReport(range[0], range[1], null, null);
        ReportsAnalyticsResponse reservationsData = getReservationReport(range[0], range[1], null);
        ReportsAnalyticsResponse deliveriesData = getDeliveryReport(range[0], range[1], null);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            Sheet summarySheet = workbook.createSheet(sanitizeSheetName(normalizedType + "_Summary"));
            int rowIdx = 0;

            Row metaRow = summarySheet.createRow(rowIdx++);
            metaRow.createCell(0).setCellValue("Report Type");
            metaRow.createCell(1).setCellValue(normalizedType);
            metaRow.createCell(2).setCellValue("Start Date");
            metaRow.createCell(3).setCellValue(range[0].toString());
            metaRow.createCell(4).setCellValue("End Date");
            metaRow.createCell(5).setCellValue(range[1].toString());

            rowIdx++;
            Row sumHeader = summarySheet.createRow(rowIdx++);
            String[] sumHeaders = {"Metric", "Value"};
            for (int i = 0; i < sumHeaders.length; i++) {
                Cell c = sumHeader.createCell(i);
                c.setCellValue(sumHeaders[i]);
                c.setCellStyle(headerStyle);
            }

            RevenueSummaryResponse rev = revenueData.getRevenueSummary();
            List<String[]> summaryRows = new ArrayList<>();
            if (rev != null) {
                summaryRows.add(new String[]{"Gross Revenue (INR)", rev.getTotalGrossRevenue().toPlainString()});
                summaryRows.add(new String[]{"Net Revenue (INR)", rev.getTotalNetRevenue().toPlainString()});
                summaryRows.add(new String[]{"Taxable Amount (INR)", rev.getTotalTaxableAmount().toPlainString()});
                summaryRows.add(new String[]{"CGST (INR)", rev.getTotalCgst().toPlainString()});
                summaryRows.add(new String[]{"SGST (INR)", rev.getTotalSgst().toPlainString()});
                summaryRows.add(new String[]{"Refunds Total (INR)", rev.getTotalRefunds().toPlainString()});
                summaryRows.add(new String[]{"Total Orders", String.valueOf(rev.getTotalOrders())});
                summaryRows.add(new String[]{"Average Order Value (INR)", rev.getAverageOrderValue().toPlainString()});
            }
            if (ordersData.getOrdersReport() != null) {
                summaryRows.add(new String[]{"Orders Count", String.valueOf(ordersData.getOrdersReport().getTotalOrders())});
            }
            if (paymentsData.getPaymentReport() != null) {
                summaryRows.add(new String[]{"Amount Paid (INR)", paymentsData.getPaymentReport().getTotalAmountPaid().toPlainString()});
            }
            if (reservationsData.getReservationReport() != null) {
                summaryRows.add(new String[]{"Reservations Count", String.valueOf(reservationsData.getReservationReport().getTotalReservations())});
                summaryRows.add(new String[]{"Reserved Guests", String.valueOf(reservationsData.getReservationReport().getTotalGuests())});
            }
            if (deliveriesData.getDeliveryReport() != null) {
                summaryRows.add(new String[]{"Deliveries Count", String.valueOf(deliveriesData.getDeliveryReport().getTotalDeliveries())});
            }

            for (String[] pair : summaryRows) {
                Row r = summarySheet.createRow(rowIdx++);
                r.createCell(0).setCellValue(pair[0]);
                r.createCell(1).setCellValue(pair[1]);
            }

            Sheet seriesSheet = workbook.createSheet("Sales_Breakdown");
            Row seriesHead = seriesSheet.createRow(0);
            String[] seriesCols = {"Period", "Start Date", "End Date", "Gross Revenue", "Net Revenue", "Tax", "Refunds", "Orders", "AOV"};
            for (int i = 0; i < seriesCols.length; i++) {
                Cell c = seriesHead.createCell(i);
                c.setCellValue(seriesCols[i]);
                c.setCellStyle(headerStyle);
            }

            int sIdx = 1;
            if (revenueData.getSalesBreakdown() != null) {
                for (SalesPointResponse pt : revenueData.getSalesBreakdown()) {
                    Row r = seriesSheet.createRow(sIdx++);
                    r.createCell(0).setCellValue(pt.getPeriodLabel());
                    r.createCell(1).setCellValue(pt.getPeriodStart() != null ? pt.getPeriodStart().toString() : "");
                    r.createCell(2).setCellValue(pt.getPeriodEnd() != null ? pt.getPeriodEnd().toString() : "");
                    r.createCell(3).setCellValue(pt.getGrossRevenue().doubleValue());
                    r.createCell(4).setCellValue(pt.getNetRevenue().doubleValue());
                    r.createCell(5).setCellValue(pt.getTaxCollected().doubleValue());
                    r.createCell(6).setCellValue(pt.getRefundsTotal().doubleValue());
                    r.createCell(7).setCellValue(pt.getOrderCount() != null ? pt.getOrderCount() : 0L);
                    r.createCell(8).setCellValue(pt.getAverageOrderValue().doubleValue());
                }
            }

            for (int i = 0; i < 6; i++) {
                summarySheet.autoSizeColumn(i);
            }
            for (int i = 0; i < seriesCols.length; i++) {
                seriesSheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            log.error("Failed generating Excel report for type {}", normalizedType, ex);
            throw new IllegalStateException("Unable to generate Excel report: " + ex.getMessage(), ex);
        }
    }

    // Dedicated exports for the remaining analytics tabs.
    private record ReportExportTable(String title, List<String> headers, List<List<Object>> rows) {}

    private boolean isStructuredExport(String type) {
        return List.of("ORDERS", "ORDERS_REPORT", "RESERVATIONS", "RESERVATION_REPORT",
                "DELIVERIES", "DELIVERY_REPORT", "CUSTOMERS", "CUSTOMER_ANALYTICS",
                "REPEAT_CUSTOMERS", "PEAK_HOURS").contains(type);
    }

    private ReportsAnalyticsResponse loadStructuredReport(String type, LocalDate[] range) {
        return switch (type) {
            case "ORDERS", "ORDERS_REPORT" -> getOrdersReport(range[0], range[1], null);
            case "RESERVATIONS", "RESERVATION_REPORT" -> getReservationReport(range[0], range[1], null);
            case "DELIVERIES", "DELIVERY_REPORT" -> getDeliveryReport(range[0], range[1], null);
            case "CUSTOMERS", "CUSTOMER_ANALYTICS" -> getCustomerAnalytics(range[0], range[1], 10);
            case "REPEAT_CUSTOMERS" -> getRepeatCustomersReport(range[0], range[1], 10);
            case "PEAK_HOURS" -> getPeakHoursReport(range[0], range[1]);
            default -> throw new IllegalArgumentException("Unsupported analytics report: " + type);
        };
    }

    private List<ReportExportTable> structuredExportTables(ReportsAnalyticsResponse data) {
        List<ReportExportTable> tables = new ArrayList<>();
        List<List<Object>> summary = new ArrayList<>();
        List<List<Object>> rows = new ArrayList<>();
        if (data.getCustomerAnalytics() != null) {
            CustomerAnalyticsResponse r = data.getCustomerAnalytics();
            summary.add(Arrays.asList("Unique customers", r.getUniqueCustomers()));
            summary.add(Arrays.asList("Repeat customers", r.getRepeatCustomerCount()));
            summary.add(Arrays.asList("One-time customers", r.getOneTimeCustomerCount()));
            summary.add(Arrays.asList("Repeat customer rate (%)", r.getRepeatCustomerRatePercent()));
            if (r.getTopRepeatCustomers() != null) {
                for (RepeatCustomerResponse c : r.getTopRepeatCustomers()) {
                    rows.add(Arrays.asList(c.getCustomerId(), c.getCustomerName(), c.getOrderCount(),
                            scaleMoney(c.getTotalSpent()), c.getLastOrderAt() == null ? "" :
                            c.getLastOrderAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a", Locale.ENGLISH))));
                }
            }
            tables.add(new ReportExportTable("Top Repeat Customers", List.of("Customer ID", "Customer",
                    "Orders", "Total spent (INR)", "Last order (IST)"), rows));
        } else if (data.getOrdersReport() != null) {
            OrdersReportResponse r = data.getOrdersReport();
            summary.add(Arrays.asList("Total orders", r.getTotalOrders()));
            summary.add(Arrays.asList("Total order value (INR)", scaleMoney(r.getTotalOrderValue())));
            r.getCountByStatus().forEach((status, count) -> rows.add(Arrays.asList(status.replace('_', ' '),
                    count, scaleMoney(r.getRevenueByStatus().get(status)))));
            tables.add(new ReportExportTable("Order Status", List.of("Status", "Orders", "Revenue (INR)"), rows));
        } else if (data.getReservationReport() != null) {
            ReservationReportResponse r = data.getReservationReport();
            summary.add(Arrays.asList("Total reservations", r.getTotalReservations()));
            summary.add(Arrays.asList("Total guests", r.getTotalGuests()));
            summary.add(Arrays.asList("Average party size", r.getAveragePartySize()));
            r.getCountByStatus().forEach((status, count) -> rows.add(Arrays.asList(status.replace('_', ' '), count)));
            tables.add(new ReportExportTable("Reservation Status", List.of("Status", "Reservations"), rows));
        } else if (data.getDeliveryReport() != null) {
            DeliveryReportResponse r = data.getDeliveryReport();
            summary.add(Arrays.asList("Total deliveries", r.getTotalDeliveries()));
            summary.add(Arrays.asList("Order subtotal (INR)", scaleMoney(r.getTotalOrderSubtotal())));
            summary.add(Arrays.asList("Delivery fees (INR)", scaleMoney(r.getTotalDeliveryFees())));
            summary.add(Arrays.asList("Average delivery distance (km)", r.getAverageDeliveryDistanceKm()));
            r.getCountByStatus().forEach((status, count) -> rows.add(Arrays.asList(status.replace('_', ' '), count)));
            tables.add(new ReportExportTable("Delivery Status", List.of("Status", "Deliveries"), rows));
        } else if (data.getPeakHours() != null) {
            DateTimeFormatter clock = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);
            for (HourlyPeakResponse hour : data.getPeakHours()) {
                String window = java.time.LocalTime.of(hour.getHourOfDay(), 0).format(clock) + " - " +
                        java.time.LocalTime.of((hour.getHourOfDay() + 1) % 24, 0).format(clock);
                rows.add(Arrays.asList(window, hour.getOrderCount(), scaleMoney(hour.getRevenue())));
            }
            tables.add(new ReportExportTable("Peak Hours", List.of("Hour window (IST)", "Orders", "Revenue (INR)"), rows));
        }
        if (!summary.isEmpty()) {
            tables.add(0, new ReportExportTable("Summary", List.of("Metric", "Value"), summary));
        }
        return tables;
    }

    private byte[] exportStructuredExcel(ReportsAnalyticsResponse data) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = workbook.createCellStyle();
            Font header = workbook.createFont();
            header.setBold(true);
            headerStyle.setFont(header);
            CellStyle decimal = workbook.createCellStyle();
            decimal.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
            Sheet meta = workbook.createSheet("Report Period");
            Row period = meta.createRow(0);
            String[] metadata = {"Report Type", data.getReportType(), "Start Date (IST)",
                    data.getStartDate().toString(), "End Date (IST)", data.getEndDate().toString()};
            for (int i = 0; i < metadata.length; i++) {
                period.createCell(i).setCellValue(metadata[i]);
                meta.autoSizeColumn(i);
            }
            for (ReportExportTable section : structuredExportTables(data)) {
                Sheet sheet = workbook.createSheet(sanitizeSheetName(section.title()));
                Row headings = sheet.createRow(0);
                for (int col = 0; col < section.headers().size(); col++) {
                    Cell cell = headings.createCell(col);
                    cell.setCellValue(section.headers().get(col));
                    cell.setCellStyle(headerStyle);
                }
                int index = 1;
                for (List<Object> values : section.rows()) {
                    Row row = sheet.createRow(index++);
                    for (int col = 0; col < values.size(); col++) {
                        Cell cell = row.createCell(col);
                        Object value = values.get(col);
                        if (value instanceof Number number) {
                            cell.setCellValue(number.doubleValue());
                            if (value instanceof BigDecimal || value instanceof Double) cell.setCellStyle(decimal);
                        } else {
                            cell.setCellValue(Objects.toString(value, ""));
                        }
                    }
                }
                if (index == 1) sheet.createRow(index).createCell(0).setCellValue("No records for selected range");
                for (int col = 0; col < section.headers().size(); col++) sheet.autoSizeColumn(col);
                sheet.createFreezePane(0, 1);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            log.error("Failed generating structured analytics Excel report", ex);
            throw new IllegalStateException("Unable to generate analytics Excel report", ex);
        }
    }

    private boolean isBestSellingExport(String type) {
        return List.of("MENU", "BEST_SELLING", "BEST_SELLING_FOOD").contains(type);
    }

    private byte[] exportBestSellingExcel(ReportsAnalyticsResponse data) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            CellStyle moneyStyle = workbook.createCellStyle();
            moneyStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
            Sheet sheet = workbook.createSheet("Best Selling Dishes");
            Row meta = sheet.createRow(0);
            String[] metadata = {"Report Type", "BEST_SELLING_FOOD", "Start Date (IST)",
                    data.getStartDate().toString(), "End Date (IST)", data.getEndDate().toString()};
            for (int i = 0; i < metadata.length; i++) {
                meta.createCell(i).setCellValue(metadata[i]);
            }
            Row header = sheet.createRow(2);
            String[] columns = {"Menu Item ID", "Dish Name", "Category", "Units Sold", "Revenue (INR)"};
            for (int i = 0; i < columns.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }
            int index = 3;
            if (data.getBestSellingFood() != null) {
                for (FoodItemPerformanceResponse item : data.getBestSellingFood()) {
                    Row row = sheet.createRow(index++);
                    row.createCell(0).setCellValue(Objects.toString(item.getMenuItemId(), ""));
                    row.createCell(1).setCellValue(Objects.toString(item.getItemName(), ""));
                    row.createCell(2).setCellValue(Objects.toString(item.getCategory(), ""));
                    row.createCell(3).setCellValue(item.getUnitsSold() == null ? 0L : item.getUnitsSold());
                    Cell revenue = row.createCell(4);
                    revenue.setCellValue(scaleMoney(item.getRevenueGenerated()).doubleValue());
                    revenue.setCellStyle(moneyStyle);
                }
            }
            if (index == 3) {
                sheet.createRow(index).createCell(0).setCellValue("No records for selected range");
            }
            for (int i = 0; i < metadata.length; i++) sheet.autoSizeColumn(i);
            sheet.createFreezePane(0, 3);
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            log.error("Failed generating best-selling dishes Excel report", ex);
            throw new IllegalStateException("Unable to generate best-selling dishes Excel report", ex);
        }
    }

    // Revenue and sales exports use the same report builders as the UI.
    private boolean isSalesExport(String reportType) {
        return List.of("REVENUE", "DAILY_SALES", "WEEKLY_SALES", "MONTHLY_SALES")
                .contains(reportType);
    }

    private ReportsAnalyticsResponse loadSalesExportData(String type, LocalDate[] range) {
        return switch (type) {
            case "DAILY_SALES" -> getDailySalesReport(range[1]);
            case "WEEKLY_SALES" -> getWeeklySalesReport(range[0]);
            case "MONTHLY_SALES" -> getMonthlySalesReport(range[0].getYear(), range[0].getMonthValue());
            default -> getRevenueReport(range[0], range[1]);
        };
    }

    private Map<String, Number> salesMetrics(RevenueSummaryResponse report) {
        Map<String, Number> metrics = new LinkedHashMap<>();
        metrics.put("Gross Revenue", scaleMoney(report.getTotalGrossRevenue()));
        metrics.put("Net Revenue", scaleMoney(report.getTotalNetRevenue()));
        metrics.put("Total Refunds", scaleMoney(report.getTotalRefunds()));
        metrics.put("Total Online Orders", report.getTotalOrders() == null ? 0L : report.getTotalOrders());
        metrics.put("Recorded Taxable Amount", scaleMoney(report.getTotalTaxableAmount()));
        metrics.put("Recorded CGST", scaleMoney(report.getTotalCgst()));
        metrics.put("Recorded SGST", scaleMoney(report.getTotalSgst()));
        metrics.put("Average Order Value", scaleMoney(report.getAverageOrderValue()));
        return metrics;
    }

    private static final String SALES_EXPORT_NOTE =
            "Gross revenue uses recorded payments (or online order totals if no payment records exist). "
            + "Net revenue subtracts refunds. Recorded taxable amounts and taxes may include unpaid "
            + "transactions. Online orders are counted separately from payments.";

    private void addSalesPdfBreakdown(Document document, ReportsAnalyticsResponse data,
            org.openpdf.text.Font headFont, org.openpdf.text.Font cellFont) throws Exception {
        Paragraph heading = new Paragraph("Sales Breakdown (INR) - grouped by " + data.getGroupBy(), headFont);
        heading.setSpacingBefore(14f);
        heading.setSpacingAfter(6f);
        document.add(heading);

        PdfPTable series = new PdfPTable(new float[]{2.2f, 1.25f, 1.25f, 1.2f, 1.1f, 0.8f, 1.1f});
        series.setWidthPercentage(100f);
        for (String header : new String[]{"Period", "Gross", "Net", "Recorded Tax", "Refunds", "Orders", "AOV"}) {
            addPdfHeader(series, header, headFont);
        }
        series.setHeaderRows(1);
        if (data.getSalesBreakdown() != null) {
            for (SalesPointResponse pt : data.getSalesBreakdown()) {
                String period = pt.getPeriodLabel();
                if (pt.getPeriodStart() != null && pt.getPeriodEnd() != null
                        && !pt.getPeriodStart().equals(pt.getPeriodEnd())) {
                    period += "\n" + pt.getPeriodStart() + " to " + pt.getPeriodEnd();
                }
                series.addCell(new Phrase(period, cellFont));
                for (BigDecimal amount : new BigDecimal[]{pt.getGrossRevenue(), pt.getNetRevenue(),
                        pt.getTaxCollected(), pt.getRefundsTotal()}) {
                    series.addCell(new Phrase(scaleMoney(amount).toPlainString(), cellFont));
                }
                series.addCell(new Phrase(String.valueOf(pt.getOrderCount() == null ? 0L : pt.getOrderCount()), cellFont));
                series.addCell(new Phrase(scaleMoney(pt.getAverageOrderValue()).toPlainString(), cellFont));
            }
        }
        document.add(series);
        Paragraph note = new Paragraph(SALES_EXPORT_NOTE, cellFont);
        note.setSpacingBefore(10f);
        document.add(note);
    }

    private byte[] exportSalesReportExcel(String type, ReportsAnalyticsResponse data) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            CellStyle moneyStyle = workbook.createCellStyle();
            moneyStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));

            Sheet summary = workbook.createSheet(sanitizeSheetName(type + "_Summary"));
            Row meta = summary.createRow(0);
            String[] metadata = {"Report Type", type, "Start Date (IST)", data.getStartDate().toString(),
                    "End Date (IST)", data.getEndDate().toString(), "Group By", data.getGroupBy()};
            for (int col = 0; col < metadata.length; col++) {
                meta.createCell(col).setCellValue(metadata[col]);
            }
            writePaymentExcelHeader(summary.createRow(2), headerStyle, "Metric", "Value");
            int rowIndex = 3;
            for (Map.Entry<String, Number> metric : salesMetrics(data.getRevenueSummary()).entrySet()) {
                boolean money = metric.getValue() instanceof BigDecimal;
                writePaymentExcelNumber(summary.createRow(rowIndex++), metric.getKey() + (money ? " (INR)" : ""),
                        metric.getValue(), money ? moneyStyle : null);
            }
            for (int col = 0; col < metadata.length; col++) summary.autoSizeColumn(col);
            summary.createRow(rowIndex + 1).createCell(0).setCellValue(SALES_EXPORT_NOTE);

            Sheet series = workbook.createSheet("Sales_Breakdown");
            Row headers = series.createRow(0);
            String[] columns = {"Period", "Start Date", "End Date", "Gross Revenue (INR)", "Net Revenue (INR)",
                    "Recorded Tax (INR)", "Refunds (INR)", "Online Orders", "AOV (INR)"};
            for (int col = 0; col < columns.length; col++) {
                Cell cell = headers.createCell(col);
                cell.setCellValue(columns[col]);
                cell.setCellStyle(headerStyle);
            }
            int index = 1;
            if (data.getSalesBreakdown() != null) {
                for (SalesPointResponse pt : data.getSalesBreakdown()) {
                    Row row = series.createRow(index++);
                    row.createCell(0).setCellValue(pt.getPeriodLabel());
                    row.createCell(1).setCellValue(pt.getPeriodStart() == null ? "" : pt.getPeriodStart().toString());
                    row.createCell(2).setCellValue(pt.getPeriodEnd() == null ? "" : pt.getPeriodEnd().toString());
                    BigDecimal[] amounts = {pt.getGrossRevenue(), pt.getNetRevenue(), pt.getTaxCollected(), pt.getRefundsTotal()};
                    for (int col = 0; col < amounts.length; col++) {
                        Cell cell = row.createCell(col + 3);
                        cell.setCellValue(scaleMoney(amounts[col]).doubleValue());
                        cell.setCellStyle(moneyStyle);
                    }
                    row.createCell(7).setCellValue(pt.getOrderCount() == null ? 0L : pt.getOrderCount());
                    Cell aov = row.createCell(8);
                    aov.setCellValue(scaleMoney(pt.getAverageOrderValue()).doubleValue());
                    aov.setCellStyle(moneyStyle);
                }
            }
            for (int col = 0; col < columns.length; col++) series.autoSizeColumn(col);
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            log.error("Failed generating sales Excel report", ex);
            throw new IllegalStateException("Unable to generate sales Excel report: " + ex.getMessage(), ex);
        }
    }

    private byte[] exportPaymentReportExcel(
            PaymentReportResponse report, LocalDate startDate, LocalDate endDate) {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            CellStyle moneyStyle = workbook.createCellStyle();
            moneyStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));

            Sheet summary = workbook.createSheet("PAYMENTS_Summary");
            Row metadata = summary.createRow(0);
            metadata.createCell(0).setCellValue("Report Type");
            metadata.createCell(1).setCellValue("PAYMENTS");
            metadata.createCell(2).setCellValue("Start Date (IST)");
            metadata.createCell(3).setCellValue(startDate.toString());
            metadata.createCell(4).setCellValue("End Date (IST)");
            metadata.createCell(5).setCellValue(endDate.toString());

            writePaymentExcelHeader(summary.createRow(2), headerStyle, "Metric", "Value");
            writePaymentExcelNumber(summary.createRow(3), "Total Transactions",
                    report.getTotalTransactions(), null);
            writePaymentExcelNumber(summary.createRow(4), "Amount Paid (INR)",
                    report.getTotalAmountPaid(), moneyStyle);
            writePaymentExcelNumber(summary.createRow(5), "Balance Due (INR)",
                    report.getTotalBalanceDue(), moneyStyle);
            writePaymentExcelNumber(summary.createRow(6), "Total Refunded (INR)",
                    report.getTotalRefunded(), moneyStyle);
            summary.createRow(8).createCell(0).setCellValue(
                    "Amount paid is the gross recorded payment before refunds.");

            Sheet statuses = workbook.createSheet("Transactions_by_Status");
            writePaymentExcelHeader(statuses.createRow(0), headerStyle,
                    "Payment Status", "Transactions");
            int statusRow = 1;
            for (Map.Entry<String, Long> entry : report.getCountByStatus().entrySet()) {
                writePaymentExcelNumber(statuses.createRow(statusRow++),
                        entry.getKey().replace('_', ' '), entry.getValue(), null);
            }

            Sheet modes = workbook.createSheet("Amount_by_Payment_Mode");
            writePaymentExcelHeader(modes.createRow(0), headerStyle,
                    "Payment Mode", "Amount Paid (INR)");
            int modeRow = 1;
            for (Map.Entry<String, BigDecimal> entry : report.getAmountByPaymentMode().entrySet()) {
                writePaymentExcelNumber(modes.createRow(modeRow++),
                        entry.getKey().replace('_', ' '), entry.getValue(), moneyStyle);
            }

            for (int col = 0; col < 6; col++) {
                summary.autoSizeColumn(col);
            }
            for (int col = 0; col < 2; col++) {
                statuses.autoSizeColumn(col);
                modes.autoSizeColumn(col);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            log.error("Failed generating payment reconciliation Excel report", ex);
            throw new IllegalStateException(
                    "Unable to generate payment reconciliation Excel report: " + ex.getMessage(), ex);
        }
    }

    private void writePaymentExcelHeader(
            Row row, CellStyle style, String first, String second) {
        Cell firstCell = row.createCell(0);
        firstCell.setCellValue(first);
        firstCell.setCellStyle(style);

        Cell secondCell = row.createCell(1);
        secondCell.setCellValue(second);
        secondCell.setCellStyle(style);
    }

    private void writePaymentExcelNumber(
            Row row, String label, Number value, CellStyle style) {
        row.createCell(0).setCellValue(label);
        Cell cell = row.createCell(1);
        cell.setCellValue(value == null ? 0.0 : value.doubleValue());
        if (style != null) {
            cell.setCellStyle(style);
        }
    }

    @Override
    public ReportsAnalyticsResponse getFilteredReport(ReportFilterRequest request) {
        ReportFilterRequest req = request != null ? request : new ReportFilterRequest();
        LocalDate[] range = normalizeDateRange(req.getStartDate(), req.getEndDate());
        String groupBy = (req.getGroupBy() == null || req.getGroupBy().isBlank())
                ? "DAY"
                : req.getGroupBy().trim().toUpperCase(Locale.ROOT);
        int limit = (req.getTopLimit() != null && req.getTopLimit() > 0) ? req.getTopLimit() : 10;

        List<PaymentTransaction> payments = filterPaymentsInRange(range[0], range[1], null, req.getPaymentMode());
        List<OrderOnline> orders = filterOrdersInRange(range[0], range[1], req.getOrderStatus());

        RevenueSummaryResponse summary = buildRevenueSummary(payments, orders);
        List<SalesPointResponse> breakdown = buildSalesBreakdown(payments, orders, range[0], range[1], groupBy);

        return ReportsAnalyticsResponse.builder()
                .reportType("FILTERED_REPORT")
                .startDate(range[0])
                .endDate(range[1])
                .groupBy(groupBy)
                .revenueSummary(summary)
                .salesBreakdown(breakdown)
                .ordersReport(getOrdersReport(range[0], range[1], req.getOrderStatus()).getOrdersReport())
                .reservationReport(getReservationReport(range[0], range[1], req.getReservationStatus()).getReservationReport())
                .paymentReport(getPaymentReport(range[0], range[1], null, req.getPaymentMode()).getPaymentReport())
                .deliveryReport(getDeliveryReport(range[0], range[1], req.getDeliveryStatus()).getDeliveryReport())
                .customerAnalytics(computeCustomerAnalytics(range[0], range[1], limit))
                .build();
    }

    @Override
    public ReportsAnalyticsResponse generateCustomReport(ReportFilterRequest request) {
        ReportFilterRequest req = request != null ? request : new ReportFilterRequest();
        LocalDate[] range = normalizeDateRange(req.getStartDate(), req.getEndDate());
        String groupBy = (req.getGroupBy() == null || req.getGroupBy().isBlank())
                ? "DAY"
                : req.getGroupBy().trim().toUpperCase(Locale.ROOT);
        int limit = (req.getTopLimit() != null && req.getTopLimit() > 0) ? req.getTopLimit() : 10;

        List<String> requestedMetrics = (req.getMetrics() == null || req.getMetrics().isEmpty())
                ? List.of("REVENUE", "SALES", "ORDERS", "RESERVATIONS", "PAYMENTS", "DELIVERIES", "CUSTOMERS", "BEST_SELLING", "WORST_SELLING", "PEAK_HOURS")
                : req.getMetrics().stream()
                        .filter(Objects::nonNull)
                        .map(m -> m.trim().toUpperCase(Locale.ROOT))
                        .distinct()
                        .toList();

        ReportsAnalyticsResponse.ReportsAnalyticsResponseBuilder builder = ReportsAnalyticsResponse.builder()
                .reportType("CUSTOM_REPORT")
                .startDate(range[0])
                .endDate(range[1])
                .groupBy(groupBy)
                .includedMetrics(requestedMetrics);

        if (requestedMetrics.contains("REVENUE") || requestedMetrics.contains("SALES")) {
            List<PaymentTransaction> payments = filterPaymentsInRange(range[0], range[1], null, req.getPaymentMode());
            List<OrderOnline> orders = filterOrdersInRange(range[0], range[1], req.getOrderStatus());
            builder.revenueSummary(buildRevenueSummary(payments, orders));
            builder.salesBreakdown(buildSalesBreakdown(payments, orders, range[0], range[1], groupBy));
        }
        if (requestedMetrics.contains("ORDERS")) {
            builder.ordersReport(getOrdersReport(range[0], range[1], req.getOrderStatus()).getOrdersReport());
        }
        if (requestedMetrics.contains("RESERVATIONS")) {
            builder.reservationReport(getReservationReport(range[0], range[1], req.getReservationStatus()).getReservationReport());
        }
        if (requestedMetrics.contains("PAYMENTS")) {
            builder.paymentReport(getPaymentReport(range[0], range[1], null, req.getPaymentMode()).getPaymentReport());
        }
        if (requestedMetrics.contains("DELIVERIES")) {
            builder.deliveryReport(getDeliveryReport(range[0], range[1], req.getDeliveryStatus()).getDeliveryReport());
        }
        if (requestedMetrics.contains("CUSTOMERS") || requestedMetrics.contains("REPEAT_CUSTOMERS")) {
            builder.customerAnalytics(computeCustomerAnalytics(range[0], range[1], limit));
        }
        if (requestedMetrics.contains("BEST_SELLING")) {
            builder.bestSellingFood(getBestSellingFood(range[0], range[1], limit).getBestSellingFood());
        }
        if (requestedMetrics.contains("WORST_SELLING")) {
            builder.worstSellingFood(getWorstSellingFood(range[0], range[1], limit).getWorstSellingFood());
        }
        if (requestedMetrics.contains("PEAK_HOURS")) {
            builder.peakHours(getPeakHoursReport(range[0], range[1]).getPeakHours());
        }

        return builder.build();
    }

    private LocalDate[] normalizeDateRange(LocalDate startDate, LocalDate endDate) {
        LocalDate today = LocalDate.now(IST_ZONE);
        LocalDate start = startDate != null ? startDate : (endDate != null ? endDate.minusDays(29) : today.minusDays(29));
        LocalDate end = endDate != null ? endDate : today;
        if (end.isBefore(start)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        return new LocalDate[]{start, end};
    }

    private boolean isWithinRange(LocalDateTime dt, LocalDate start, LocalDate end) {
        if (dt == null) {
            return false;
        }
        LocalDate d = dt.atZone(IST_ZONE).toLocalDate();
        return !d.isBefore(start) && !d.isAfter(end);
    }

    // Gross captured amounts by actual installment mode; refunds remain separate.
    private Map<String, BigDecimal> paymentAmountsByMode(PaymentTransaction payment) {
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        BigDecimal paid = safeDecimal(payment.getAmountPaid());
        String fallback = payment.getPaymentMode() == null ? "UNKNOWN" : payment.getPaymentMode().name();
        if (payment.getInstallments() != null) {
            for (var installment : payment.getInstallments()) {
                if (installment.getStatus() != com.godavariskitchen.enums.PaymentStatus.CAPTURED) continue;
                BigDecimal amount = safeDecimal(installment.getAmount());
                if (amount.signum() <= 0) continue;
                String mode = installment.getPaymentMode() == null ? "UNKNOWN" : installment.getPaymentMode().name();
                amounts.merge(mode, amount, BigDecimal::add);
            }
        }
        BigDecimal recorded = amounts.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (recorded.compareTo(paid) > 0) {
            log.warn("Payment {} installment total exceeds recorded paid amount", payment.getId());
            amounts.clear();
            amounts.put("UNRECONCILED", paid);
        } else if (recorded.compareTo(paid) < 0 || amounts.isEmpty()) {
            amounts.merge(amounts.isEmpty() ? fallback : "UNRECONCILED", paid.subtract(recorded), BigDecimal::add);
        }
        return amounts;
    }

    private List<PaymentTransaction> filterPaymentsInRange(
            LocalDate start, LocalDate end, String statusFilter, String modeFilter) {
        return paymentTransactionRepository.findAll().stream()
                .filter(p -> {
                    LocalDateTime refTime = p.getPaidAt() != null ? p.getPaidAt() : p.getCreatedAt();
                    return isWithinRange(refTime, start, end);
                })
                .filter(p -> statusFilter == null || statusFilter.isBlank()
                        || (p.getStatus() != null && p.getStatus().name().equalsIgnoreCase(statusFilter.trim())))
                .filter(p -> modeFilter == null || modeFilter.isBlank()
                        || paymentAmountsByMode(p).keySet().stream().anyMatch(mode -> mode.equalsIgnoreCase(modeFilter.trim())))
                .toList();
    }

    private List<OrderOnline> filterOrdersInRange(LocalDate start, LocalDate end, String statusFilter) {
        return orderOnlineRepository.findAll().stream()
                .filter(o -> isWithinRange(readLocalDateTime(o, "getCreatedAt", "getOrderTime"), start, end))
                .filter(o -> statusFilter == null || statusFilter.isBlank()
                        || safeStatus(readEnumOrString(o, "getStatus", "")).equalsIgnoreCase(statusFilter.trim()))
                .toList();
    }

    private List<Reservation> filterReservationsInRange(LocalDate start, LocalDate end, String statusFilter) {
        return reservationRepository.findAll().stream()
                .filter(r -> {
                    LocalDateTime dt = r.getReservationDate() != null ? r.getReservationDate() : r.getCreatedAt();
                    return isWithinRange(dt, start, end);
                })
                .filter(r -> statusFilter == null || statusFilter.isBlank()
                        || (r.getStatus() != null && r.getStatus().name().equalsIgnoreCase(statusFilter.trim())))
                .toList();
    }

    private List<HomeDelivery> filterDeliveriesInRange(LocalDate start, LocalDate end, String statusFilter) {
        return homeDeliveryRepository.findAll().stream()
                .filter(d -> isWithinRange(readLocalDateTime(d, "getCreatedAt", "getAssignedAt"), start, end))
                .filter(d -> statusFilter == null || statusFilter.isBlank()
                        || safeStatus(readEnumOrString(d, "getStatus", "getDeliveryStatus", "")).equalsIgnoreCase(statusFilter.trim()))
                .toList();
    }

    private RevenueSummaryResponse buildRevenueSummary(List<PaymentTransaction> payments, List<OrderOnline> orders) {
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal taxable = BigDecimal.ZERO;
        BigDecimal cgst = BigDecimal.ZERO;
        BigDecimal sgst = BigDecimal.ZERO;
        BigDecimal refunds = BigDecimal.ZERO;

        for (PaymentTransaction p : payments) {
            String st = p.getStatus() != null ? p.getStatus().name() : "";
            if (!"FAILED".equalsIgnoreCase(st) && !"CANCELLED".equalsIgnoreCase(st)) {
                gross = gross.add(safeDecimal(p.getAmountPaid()));
                taxable = taxable.add(safeDecimal(p.getTaxableAmount()));
                cgst = cgst.add(safeDecimal(p.getCgstAmount()));
                sgst = sgst.add(safeDecimal(p.getSgstAmount()));
            }
            refunds = refunds.add(safeDecimal(p.getTotalRefundedAmount()));
        }

        if (payments.isEmpty() && !orders.isEmpty()) {
            for (OrderOnline o : orders) {
                gross = gross.add(readBigDecimal(o, "getTotalAmount", "getGrandTotal", "getAmount"));
            }
            taxable = gross;
        }

        BigDecimal net = gross.subtract(refunds);
        long orderCount = orders.size();
        BigDecimal aov = orderCount > 0
                ? gross.divide(BigDecimal.valueOf(orderCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return RevenueSummaryResponse.builder()
                .totalGrossRevenue(scaleMoney(gross))
                .totalNetRevenue(scaleMoney(net))
                .totalTaxableAmount(scaleMoney(taxable))
                .totalCgst(scaleMoney(cgst))
                .totalSgst(scaleMoney(sgst))
                .totalRefunds(scaleMoney(refunds))
                .totalOrders(orderCount)
                .averageOrderValue(scaleMoney(aov))
                .build();
    }

    private List<SalesPointResponse> buildSalesBreakdown(
            List<PaymentTransaction> payments,
            List<OrderOnline> orders,
            LocalDate start,
            LocalDate end,
            String groupBy) {

        String mode = groupBy != null ? groupBy.toUpperCase(Locale.ROOT) : "DAY";
        Map<String, SalesPointResponse> buckets = new LinkedHashMap<>();

        LocalDate cursor = start;
        while (!cursor.isAfter(end)) {
            LocalDate[] bounds = bucketBounds(cursor, mode);
            String label = bucketLabel(bounds[0], mode);
            buckets.putIfAbsent(label, SalesPointResponse.builder()
                    .periodLabel(label)
                    .periodStart(bounds[0])
                    .periodEnd(bounds[1].isAfter(end) ? end : bounds[1])
                    .grossRevenue(BigDecimal.ZERO)
                    .netRevenue(BigDecimal.ZERO)
                    .taxCollected(BigDecimal.ZERO)
                    .refundsTotal(BigDecimal.ZERO)
                    .orderCount(0L)
                    .averageOrderValue(BigDecimal.ZERO)
                    .build());
            cursor = bounds[1].plusDays(1);
        }

        for (PaymentTransaction p : payments) {
            LocalDateTime dt = p.getPaidAt() != null ? p.getPaidAt() : p.getCreatedAt();
            if (dt == null) continue;
            LocalDate d = dt.atZone(IST_ZONE).toLocalDate();
            String label = bucketLabel(bucketBounds(d, mode)[0], mode);
            SalesPointResponse pt = buckets.get(label);
            if (pt != null) {
                BigDecimal paid = safeDecimal(p.getAmountPaid());
                BigDecimal tax = safeDecimal(p.getCgstAmount()).add(safeDecimal(p.getSgstAmount()));
                BigDecimal ref = safeDecimal(p.getTotalRefundedAmount());
                pt.setGrossRevenue(pt.getGrossRevenue().add(paid));
                pt.setTaxCollected(pt.getTaxCollected().add(tax));
                pt.setRefundsTotal(pt.getRefundsTotal().add(ref));
                pt.setNetRevenue(pt.getGrossRevenue().subtract(pt.getRefundsTotal()));
            }
        }

        for (OrderOnline o : orders) {
            LocalDateTime dt = readLocalDateTime(o, "getCreatedAt", "getOrderTime");
            if (dt == null) continue;
            LocalDate d = dt.atZone(IST_ZONE).toLocalDate();
            String label = bucketLabel(bucketBounds(d, mode)[0], mode);
            SalesPointResponse pt = buckets.get(label);
            if (pt != null) {
                pt.setOrderCount(pt.getOrderCount() + 1);
                if (payments.isEmpty()) {
                    BigDecimal amt = readBigDecimal(o, "getTotalAmount", "getGrandTotal", "getAmount");
                    pt.setGrossRevenue(pt.getGrossRevenue().add(amt));
                    pt.setNetRevenue(pt.getNetRevenue().add(amt));
                }
            }
        }

        for (SalesPointResponse pt : buckets.values()) {
            pt.setGrossRevenue(scaleMoney(pt.getGrossRevenue()));
            pt.setNetRevenue(scaleMoney(pt.getNetRevenue()));
            pt.setTaxCollected(scaleMoney(pt.getTaxCollected()));
            pt.setRefundsTotal(scaleMoney(pt.getRefundsTotal()));
            long cnt = pt.getOrderCount() != null ? pt.getOrderCount() : 0L;
            pt.setAverageOrderValue(cnt > 0
                    ? scaleMoney(pt.getGrossRevenue().divide(BigDecimal.valueOf(cnt), 2, RoundingMode.HALF_UP))
                    : BigDecimal.ZERO);
        }

        return new ArrayList<>(buckets.values());
    }

    private LocalDate[] bucketBounds(LocalDate date, String mode) {
        return switch (mode) {
            case "WEEK" -> {
                LocalDate wkStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                yield new LocalDate[]{wkStart, wkStart.plusDays(6)};
            }
            case "MONTH" -> {
                YearMonth ym = YearMonth.from(date);
                yield new LocalDate[]{ym.atDay(1), ym.atEndOfMonth()};
            }
            default -> new LocalDate[]{date, date};
        };
    }

    private String bucketLabel(LocalDate bucketStart, String mode) {
        return switch (mode) {
            case "WEEK" -> {
                int weekNum = bucketStart.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
                yield bucketStart.getYear() + "-W" + String.format(Locale.ROOT, "%02d", weekNum);
            }
            case "MONTH" -> YearMonth.from(bucketStart).toString();
            default -> bucketStart.format(DATE_FMT);
        };
    }

    private List<FoodItemPerformanceResponse> computeFoodPerformance(LocalDate start, LocalDate end) {
        Map<Long, Menu> menuById = menuRepository.findAll().stream()
                .collect(Collectors.toMap(Menu::getId, m -> m, (a, b) -> a));

        Map<Long, Long> unitsMap = new HashMap<>();
        Map<Long, BigDecimal> revenueMap = new HashMap<>();

        List<OrderItem> items = orderItemRepository.findAll();
        for (OrderItem item : items) {
            LocalDateTime dt = readLocalDateTime(item, "getCreatedAt");
            if (dt != null && !isWithinRange(dt, start, end)) {
                continue;
            }
            Long menuId = readLong(item, "getMenuItemId", "getMenuId");
            if (menuId == null) {
                Object menuObj = readObject(item, "getMenu", "getMenuItem");
                if (menuObj instanceof Menu m) {
                    menuId = m.getId();
                }
            }
            if (menuId == null) continue;

            long qty = readLong(item, "getQuantity") != null ? readLong(item, "getQuantity") : 1L;
            BigDecimal lineTotal = readBigDecimal(item, "getTotalPrice", "getSubtotal", "getLineTotal");
            if (lineTotal.compareTo(BigDecimal.ZERO) == 0 && menuById.containsKey(menuId) && menuById.get(menuId).getPrice() != null) {
                lineTotal = menuById.get(menuId).getPrice().multiply(BigDecimal.valueOf(qty));
            }

            unitsMap.merge(menuId, qty, Long::sum);
            revenueMap.merge(menuId, lineTotal, BigDecimal::add);
        }

        for (Menu menu : menuRepository.findAll()) {
            if (Boolean.TRUE.equals(menu.getActive())) {
                unitsMap.putIfAbsent(menu.getId(), 0L);
                revenueMap.putIfAbsent(menu.getId(), BigDecimal.ZERO);
            }
        }

        List<FoodItemPerformanceResponse> result = new ArrayList<>();
        for (Map.Entry<Long, Long> entry : unitsMap.entrySet()) {
            Long id = entry.getKey();
            Menu menu = menuById.get(id);
            result.add(FoodItemPerformanceResponse.builder()
                    .menuItemId(id)
                    .itemName(menu != null ? menu.getName() : "Item #" + id)
                    .category(menu != null && menu.getCategory() != null ? menu.getCategory().name() : "GENERAL")
                    .unitsSold(entry.getValue())
                    .revenueGenerated(scaleMoney(revenueMap.getOrDefault(id, BigDecimal.ZERO)))
                    .build());
        }
        return result;
    }

    private CustomerAnalyticsResponse computeCustomerAnalytics(LocalDate start, LocalDate end, Integer topLimit) {
        int limit = (topLimit != null && topLimit > 0) ? topLimit : 10;
        List<OrderOnline> orders = filterOrdersInRange(start, end, null);

        Map<Long, List<OrderOnline>> byCustomer = new LinkedHashMap<>();
        for (OrderOnline o : orders) {
            Long custId = readLong(o, "getCustomerId", "getUserId");
            if (custId != null) {
                byCustomer.computeIfAbsent(custId, k -> new ArrayList<>()).add(o);
            }
        }

        long uniqueCustomers = byCustomer.size();
        long repeatCount = 0L;
        List<RepeatCustomerResponse> repeatList = new ArrayList<>();

        for (Map.Entry<Long, List<OrderOnline>> entry : byCustomer.entrySet()) {
            List<OrderOnline> custOrders = entry.getValue();
            if (custOrders.size() > 1) {
                repeatCount++;
                BigDecimal spent = BigDecimal.ZERO;
                LocalDateTime lastAt = null;
                String name = "Customer #" + entry.getKey();
                String phone = "";

                for (OrderOnline co : custOrders) {
                    spent = spent.add(readBigDecimal(co, "getTotalAmount", "getGrandTotal", "getAmount"));
                    LocalDateTime dt = readLocalDateTime(co, "getCreatedAt", "getOrderTime");
                    if (dt != null && (lastAt == null || dt.isAfter(lastAt))) {
                        lastAt = dt;
                    }
                    String n = readString(co, "getCustomerName");
                    if (n != null && !n.isBlank()) name = n;
                    String p = readString(co, "getCustomerPhone", "getPhone");
                    if (p != null && !p.isBlank()) phone = p;
                }

                repeatList.add(RepeatCustomerResponse.builder()
                        .customerId(entry.getKey())
                        .customerName(name)
                        .customerPhone(phone)
                        .orderCount((long) custOrders.size())
                        .totalSpent(scaleMoney(spent))
                        .lastOrderAt(lastAt)
                        .build());
            }
        }

        repeatList.sort(Comparator.comparing(RepeatCustomerResponse::getOrderCount).reversed()
                .thenComparing(RepeatCustomerResponse::getTotalSpent, Comparator.reverseOrder()));

        long oneTime = Math.max(0L, uniqueCustomers - repeatCount);
        double rate = uniqueCustomers == 0
                ? 0.0
                : Math.round((repeatCount * 10000.0 / uniqueCustomers)) / 100.0;

        return CustomerAnalyticsResponse.builder()
                .uniqueCustomers(uniqueCustomers)
                .repeatCustomerCount(repeatCount)
                .oneTimeCustomerCount(oneTime)
                .repeatCustomerRatePercent(rate)
                .topRepeatCustomers(repeatList.stream().limit(limit).toList())
                .build();
    }

    private void addPdfHeader(PdfPTable table, String text, org.openpdf.text.Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell.setPadding(6f);
        table.addCell(cell);
    }

    private void populatePdfRows(PdfPTable table, ReportsAnalyticsResponse data, org.openpdf.text.Font font) {
        List<String[]> rows = new ArrayList<>();
        if (data.getRevenueSummary() != null) {
            RevenueSummaryResponse r = data.getRevenueSummary();
            salesMetrics(r).forEach((label, value) ->
                    rows.add(new String[]{label, value instanceof BigDecimal amount
                            ? "INR " + scaleMoney(amount).toPlainString() : String.valueOf(value)}));
        }
        if (data.getOrdersReport() != null) {
            rows.add(new String[]{"Total Orders", String.valueOf(data.getOrdersReport().getTotalOrders())});
            rows.add(new String[]{"Total Order Value", "INR " + data.getOrdersReport().getTotalOrderValue()});
        }
        if (data.getReservationReport() != null) {
            rows.add(new String[]{"Total Reservations", String.valueOf(data.getReservationReport().getTotalReservations())});
            rows.add(new String[]{"Total Guests", String.valueOf(data.getReservationReport().getTotalGuests())});
        }
        if (data.getPaymentReport() != null) {
            PaymentReportResponse report = data.getPaymentReport();
            rows.add(new String[]{"Total Transactions", String.valueOf(report.getTotalTransactions())});
            rows.add(new String[]{"Amount Paid", "INR " + report.getTotalAmountPaid().toPlainString()});
            rows.add(new String[]{"Balance Due", "INR " + report.getTotalBalanceDue().toPlainString()});
            rows.add(new String[]{"Total Refunded", "INR " + report.getTotalRefunded().toPlainString()});

            rows.add(new String[]{"Transactions by Status", "Count"});
            report.getCountByStatus().forEach((status, count) ->
                    rows.add(new String[]{status.replace('_', ' '), String.valueOf(count)}));
            if (report.getCountByStatus().isEmpty()) {
                rows.add(new String[]{"No transactions in selected period", "0"});
            }

            rows.add(new String[]{"Amount Paid by Payment Mode", "Amount (INR)"});
            report.getAmountByPaymentMode().forEach((mode, amount) ->
                    rows.add(new String[]{mode.replace('_', ' '), "INR " + amount.toPlainString()}));
            if (report.getAmountByPaymentMode().isEmpty()) {
                rows.add(new String[]{"No payment modes in selected period", "INR 0.00"});
            }
        }
        if (data.getDeliveryReport() != null) {
            rows.add(new String[]{"Total Deliveries", String.valueOf(data.getDeliveryReport().getTotalDeliveries())});
            rows.add(new String[]{"Delivery Fees", "INR " + data.getDeliveryReport().getTotalDeliveryFees()});
        }
        if (data.getCustomerAnalytics() != null) {
            rows.add(new String[]{"Unique Customers", String.valueOf(data.getCustomerAnalytics().getUniqueCustomers())});
            rows.add(new String[]{"Repeat Customers", String.valueOf(data.getCustomerAnalytics().getRepeatCustomerCount())});
        }
        if (rows.isEmpty()) {
            rows.add(new String[]{"Status", "No records for selected range"});
        }
        for (String[] pair : rows) {
            table.addCell(new Phrase(pair[0], font));
            table.addCell(new Phrase(pair[1], font));
        }
    }

    private String sanitizeSheetName(String raw) {
        String cleaned = raw.replaceAll("[\\\\/?*\\[\\]:]", "_");
        return cleaned.length() > 31 ? cleaned.substring(0, 31) : cleaned;
    }

    private BigDecimal safeDecimal(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    private BigDecimal scaleMoney(BigDecimal val) {
        return (val != null ? val : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private Map<String, BigDecimal> scaleMapValues(Map<String, BigDecimal> map) {
        Map<String, BigDecimal> out = new LinkedHashMap<>();
        map.forEach((k, v) -> out.put(k, scaleMoney(v)));
        return out;
    }

    private String safeStatus(String s) {
        return (s == null || s.isBlank()) ? "UNKNOWN" : s.trim().toUpperCase(Locale.ROOT);
    }

    private Object readObject(Object target, String... getters) {
        if (target == null) return null;
        for (String getter : getters) {
            try {
                var method = target.getClass().getMethod(getter);
                Object val = method.invoke(target);
                if (val != null) return val;
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return null;
    }

    private Long readLong(Object target, String... getters) {
        Object val = readObject(target, getters);
        if (val instanceof Long l) return l;
        if (val instanceof Integer i) return i.longValue();
        if (val instanceof Number n) return n.longValue();
        return null;
    }

    private Double readDouble(Object target, String... getters) {
        Object val = readObject(target, getters);
        if (val instanceof Double d) return d;
        if (val instanceof Float f) return f.doubleValue();
        if (val instanceof BigDecimal bd) return bd.doubleValue();
        if (val instanceof Number n) return n.doubleValue();
        return null;
    }

    private BigDecimal readBigDecimal(Object target, String... getters) {
        Object val = readObject(target, getters);
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Double d) return BigDecimal.valueOf(d);
        if (val instanceof Float f) return BigDecimal.valueOf(f.doubleValue());
        if (val instanceof Long l) return BigDecimal.valueOf(l);
        if (val instanceof Integer i) return BigDecimal.valueOf(i);
        return BigDecimal.ZERO;
    }

    private String readString(Object target, String... getters) {
        Object val = readObject(target, getters);
        return val != null ? val.toString() : null;
    }

    private String readEnumOrString(Object target, String... getters) {
        String fallback = getters.length > 0 ? getters[getters.length - 1] : "UNKNOWN";
        String[] methodNames = getters.length > 1
                ? Arrays.copyOf(getters, getters.length - 1)
                : getters;
        for (String mName : methodNames) {
            try {
                var method = target.getClass().getMethod(mName);
                Object val = method.invoke(target);
                if (val instanceof Enum<?> e) return e.name();
                if (val != null) return val.toString();
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return fallback;
    }

    private LocalDateTime readLocalDateTime(Object target, String... getters) {
        Object val = readObject(target, getters);
        if (val instanceof LocalDateTime ldt) return ldt;
        if (val instanceof java.time.Instant inst) return LocalDateTime.ofInstant(inst, IST_ZONE);
        return null;
    }
}