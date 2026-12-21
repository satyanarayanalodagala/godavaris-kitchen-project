package com.godavariskitchen.service.impl;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
import com.godavariskitchen.entity.KitchenTicket;
import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.entity.MenuReview;
import com.godavariskitchen.entity.Order;
import com.godavariskitchen.entity.OrderItem;
import com.godavariskitchen.entity.PaymentTransaction;
import com.godavariskitchen.entity.Reservation;
import com.godavariskitchen.entity.StaffShiftAttendance;
import com.godavariskitchen.entity.SupportTicket;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.AttendanceStatus;
import com.godavariskitchen.enums.KitchenOrderStatus;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.enums.PaymentStatus;
import com.godavariskitchen.enums.PaymentMode;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.enums.Role;
import com.godavariskitchen.enums.TicketPriority;
import com.godavariskitchen.enums.TicketStatus;
import com.godavariskitchen.repository.DailyExpenseRepository;
import com.godavariskitchen.repository.InventoryItemRepository;
import com.godavariskitchen.repository.KitchenTicketRepository;
import com.godavariskitchen.repository.MenuRepository;
import com.godavariskitchen.repository.MenuReviewRepository;
import com.godavariskitchen.repository.OrderRepository;
import com.godavariskitchen.repository.PaymentTransactionRepository;
import com.godavariskitchen.repository.ReservationRepository;
import com.godavariskitchen.repository.StaffShiftAttendanceRepository;
import com.godavariskitchen.repository.SupportTicketRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.security.JwtService;
import com.godavariskitchen.service.ManagerDashboardService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ManagerDashboardServiceImpl implements ManagerDashboardService {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    private static final int TOTAL_RESTAURANT_TABLES = 25;
    private static final int TOTAL_RESTAURANT_SEATS = 100;

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final ReservationRepository reservationRepository;
    private final MenuRepository menuRepository;
    private final MenuReviewRepository menuReviewRepository;
    private final KitchenTicketRepository kitchenTicketRepository;
    private final StaffShiftAttendanceRepository staffShiftAttendanceRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final DailyExpenseRepository dailyExpenseRepository;
    private final SupportTicketRepository supportTicketRepository;

    // =========================================================================
    // #179: RESTAURANT MANAGER LOGIN
    // =========================================================================
    @Override
    public ManagerLoginResponse loginManager(ManagerLoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.getEmail().trim())
                .orElseThrow(() -> new BadCredentialsException("Invalid manager credentials"));

        Set<Role> allowedManagerRoles = EnumSet.of(Role.MANAGER, Role.ADMIN);
        if (!allowedManagerRoles.contains(user.getRole())) {
            throw new BadCredentialsException("Access denied: User does not have Restaurant Manager privileges");
        }

        if (Boolean.FALSE.equals(user.getActive())) {
            throw new BadCredentialsException("Manager account is deactivated");
        }

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(user.getEmail(), request.getPassword())
        );

        String accessToken = jwtService.generateToken(user.getEmail());

        return ManagerLoginResponse.builder()
                .message("Restaurant Manager login successful")
                .accessToken(accessToken)
                .tokenType("Bearer")
                .managerId(user.getId())
                .fullName(user.getFirstName() + " " + user.getLastName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .loggedInAt(LocalDateTime.now(IST_ZONE))
                .build();
    }

    // =========================================================================
    // #180: DAILY ORDERS COUNT
    // =========================================================================
    @Override
    public DailyOrdersResponse getDailyOrdersSummary(LocalDate date) {
        LocalDate targetDate = (date != null) ? date : LocalDate.now(IST_ZONE);
        LocalDateTime start = targetDate.atStartOfDay();
        LocalDateTime end = targetDate.atTime(LocalTime.MAX);

        List<Order> dayOrders = orderRepository.findAll().stream()
                .filter(o -> o.getOrderDate() != null && !o.getOrderDate().isBefore(start) && !o.getOrderDate().isAfter(end))
                .toList();

        long totalOrders = dayOrders.size();
        long deliveredCount = dayOrders.stream().filter(o -> o.getStatus() == OrderStatus.DELIVERED).count();
        long cancelledCount = dayOrders.stream().filter(o -> o.getStatus() == OrderStatus.CANCELLED).count();
        long activeCount = dayOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.DELIVERED && o.getStatus() != OrderStatus.CANCELLED)
                .count();

        Map<String, Long> statusBreakdown = dayOrders.stream()
                .collect(Collectors.groupingBy(o -> o.getStatus().name(), Collectors.counting()));

        List<KitchenTicket> dayKots = kitchenTicketRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(start, end);
        Map<String, Long> orderTypeBreakdown = dayKots.stream()
                .collect(Collectors.groupingBy(k -> k.getOrderType().name(), Collectors.counting()));

        return DailyOrdersResponse.builder()
                .date(targetDate)
                .totalDailyOrders(totalOrders)
                .completedOrders(deliveredCount)
                .inProgressOrders(activeCount)
                .cancelledOrders(cancelledCount)
                .kitchenTicketsGenerated(dayKots.size())
                .statusBreakdown(statusBreakdown)
                .orderTypeBreakdown(orderTypeBreakdown)
                .build();
    }

    // =========================================================================
    // #181: TOTAL REVENUE
    // =========================================================================
    @Override
    public TotalRevenueResponse getTotalRevenueSummary(LocalDate startDate, LocalDate endDate) {
        List<Order> allOrders = orderRepository.findAll();
        List<PaymentTransaction> allPayments = paymentTransactionRepository.findAll();

        List<Order> filteredOrders = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .filter(o -> isWithinDateRange(o.getOrderDate(), startDate, endDate))
                .toList();

        BigDecimal grossOrderRevenue = filteredOrders.stream()
                .map(o -> safeAmount(o.getTotalAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalTaxCollected = filteredOrders.stream()
                .map(o -> safeAmount(o.getTaxAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalDiscountsGiven = filteredOrders.stream()
                .map(o -> safeAmount(o.getDiscountAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<PaymentTransaction> filteredPayments = allPayments.stream()
                .filter(p -> isWithinDateRange(p.getCreatedAt(), startDate, endDate))
                .toList();

        Set<PaymentStatus> capturedStatuses = EnumSet.of(
                PaymentStatus.CAPTURED,
                PaymentStatus.PAID,
                PaymentStatus.PARTIALLY_PAID,
                PaymentStatus.PARTIALLY_REFUNDED
        );

        BigDecimal capturedGatewayAmount = filteredPayments.stream()
                .filter(p -> p.getStatus() != null && capturedStatuses.contains(p.getStatus()))
                .map(this::capturedGatewayAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalRefunded = filteredPayments.stream()
                .map(p -> safeAmount(p.getTotalRefundedAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netRevenue = grossOrderRevenue.subtract(totalRefunded).max(BigDecimal.ZERO);
        BigDecimal avgOrderValue = filteredOrders.isEmpty()
                ? BigDecimal.ZERO
                : grossOrderRevenue.divide(BigDecimal.valueOf(filteredOrders.size()), 2, RoundingMode.HALF_UP);

        return TotalRevenueResponse.builder()
                .periodStart(startDate != null ? startDate.toString() : "ALL_TIME")
                .periodEnd(endDate != null ? endDate.toString() : "TODAY")
                .billableOrdersCount(filteredOrders.size())
                .grossOrderRevenue(grossOrderRevenue)
                .capturedPaymentGatewayRevenue(capturedGatewayAmount)
                .totalTaxCollected(totalTaxCollected)
                .totalDiscountsGiven(totalDiscountsGiven)
                .totalRefundedAmount(totalRefunded)
                .netRevenue(netRevenue)
                .averageOrderValue(avgOrderValue)
                .currency("INR")
                .build();
    }

    // =========================================================================
    // #182: TABLE OCCUPANCY %
    // =========================================================================
    @Override
    public TableOccupancyResponse getTableOccupancyMetrics(LocalDate date) {
        LocalDate targetDate = (date != null) ? date : LocalDate.now(IST_ZONE);
        LocalDateTime start = targetDate.atStartOfDay();
        LocalDateTime end = targetDate.atTime(LocalTime.MAX);

        List<Reservation> dayReservations = reservationRepository.findAll().stream()
                .filter(r -> r.getReservationDate() != null
                        && !r.getReservationDate().isBefore(start)
                        && !r.getReservationDate().isAfter(end))
                .toList();

        List<Reservation> activeReservations = dayReservations.stream()
                .filter(r -> r.getStatus() != ReservationStatus.CANCELLED)
                .toList();

        int occupiedTables = Math.min(TOTAL_RESTAURANT_TABLES, activeReservations.size());
        int occupiedSeats = activeReservations.stream()
                .mapToInt(r -> r.getNumberOfGuests() != null ? r.getNumberOfGuests() : 2)
                .sum();

        double tableOccupancyPct = roundTwoDecimals((occupiedTables * 100.0) / TOTAL_RESTAURANT_TABLES);
        double seatOccupancyPct = Math.min(100.0, roundTwoDecimals((occupiedSeats * 100.0) / TOTAL_RESTAURANT_SEATS));

        Map<String, Long> reservationStatusBreakdown = dayReservations.stream()
                .collect(Collectors.groupingBy(r -> r.getStatus().name(), Collectors.counting()));

        return TableOccupancyResponse.builder()
                .date(targetDate)
                .totalTables(TOTAL_RESTAURANT_TABLES)
                .occupiedTables(occupiedTables)
                .availableTables(Math.max(0, TOTAL_RESTAURANT_TABLES - occupiedTables))
                .tableOccupancyPercentage(tableOccupancyPct)
                .totalSeatingCapacity(TOTAL_RESTAURANT_SEATS)
                .bookedGuests(occupiedSeats)
                .seatOccupancyPercentage(seatOccupancyPct)
                .reservationStatusBreakdown(reservationStatusBreakdown)
                .build();
    }

    // =========================================================================
    // #183: CUSTOMER COUNT
    // =========================================================================
    @Override
    public CustomerCountResponse getCustomerCountMetrics() {
        LocalDate today = LocalDate.now(IST_ZONE);
        LocalDate firstDayOfMonth = today.withDayOfMonth(1);

        List<User> customers = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.CUSTOMER)
                .toList();

        long totalCustomers = customers.size();
        long activeCustomers = customers.stream().filter(u -> Boolean.TRUE.equals(u.getActive())).count();
        long verifiedCustomers = customers.stream().filter(u -> Boolean.TRUE.equals(u.getEmailVerified())).count();
        long newCustomersToday = customers.stream()
                .filter(u -> u.getCreatedAt() != null && u.getCreatedAt().toLocalDate().isEqual(today))
                .count();
        long newCustomersThisMonth = customers.stream()
                .filter(u -> u.getCreatedAt() != null && !u.getCreatedAt().toLocalDate().isBefore(firstDayOfMonth))
                .count();

        long repeatOrderingCustomers = orderRepository.findAll().stream()
                .collect(Collectors.groupingBy(Order::getCustomerId, Collectors.counting()))
                .values().stream()
                .filter(count -> count > 1)
                .count();

        return CustomerCountResponse.builder()
                .totalRegisteredCustomers(totalCustomers)
                .activeCustomers(activeCustomers)
                .emailVerifiedCustomers(verifiedCustomers)
                .newCustomersToday(newCustomersToday)
                .newCustomersThisMonth(newCustomersThisMonth)
                .repeatCustomers(repeatOrderingCustomers)
                .build();
    }

    // =========================================================================
    // #184: PENDING ORDERS COUNT
    // =========================================================================
    @Override
    public PendingOrdersResponse getPendingOrdersCount() {
        Set<OrderStatus> pendingStatuses = EnumSet.of(
                OrderStatus.PLACED,
                OrderStatus.CONFIRMED,
                OrderStatus.PREPARING,
                OrderStatus.OUT_FOR_DELIVERY
        );

        List<Order> pendingOrders = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() != null && pendingStatuses.contains(o.getStatus()))
                .sorted(Comparator.comparing(Order::getOrderDate))
                .toList();

        Map<String, Long> breakdown = pendingOrders.stream()
                .collect(Collectors.groupingBy(o -> o.getStatus().name(), Collectors.counting()));

        Set<KitchenOrderStatus> activeKotStatuses = EnumSet.of(
                KitchenOrderStatus.NEW,
                KitchenOrderStatus.ACCEPTED,
                KitchenOrderStatus.PREPARING,
                KitchenOrderStatus.READY
        );
        long activeKitchenTickets = kitchenTicketRepository.countByStatusIn(activeKotStatuses);

        List<PendingOrdersResponse.PendingOrderSummary> queuePreview = pendingOrders.stream().limit(10)
                .map(o -> PendingOrdersResponse.PendingOrderSummary.builder()
                        .orderId(o.getId())
                        .orderNumber(o.getOrderNumber())
                        .status(o.getStatus().name())
                        .totalAmount(o.getTotalAmount())
                        .orderDate(o.getOrderDate())
                        .build())
                .toList();

        return PendingOrdersResponse.builder()
                .totalPendingOrders(pendingOrders.size())
                .activeKitchenTickets(activeKitchenTickets)
                .statusBreakdown(breakdown)
                .oldestPendingOrders(queuePreview)
                .build();
    }

    // =========================================================================
    // #185: AVERAGE RATING
    // =========================================================================
    @Override
    public AverageRatingResponse getAverageRatingSummary() {
        List<MenuReview> allReviews = menuReviewRepository.findAll();

        double overallAverage = allReviews.stream()
                .mapToInt(MenuReview::getRating)
                .average()
                .orElse(0.0);

        Map<Integer, Long> starDistribution = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            final int s = star;
            starDistribution.put(star, allReviews.stream().filter(r -> r.getRating() == s).count());
        }

        Map<Long, String> menuNameMap = menuRepository.findAll().stream()
                .collect(Collectors.toMap(Menu::getId, Menu::getName, (a, b) -> a));

        List<Object[]> rawItemRatings = menuReviewRepository.findAverageRatingsForAllMenuItems();
        List<AverageRatingResponse.MenuItemRatingSummary> itemRatings = rawItemRatings.stream()
                .map(row -> {
                    Long menuId = (Long) row[0];
                    Double avg = (Double) row[1];
                    Long count = (Long) row[2];
                    return AverageRatingResponse.MenuItemRatingSummary.builder()
                            .menuId(menuId)
                            .itemName(menuNameMap.getOrDefault(menuId, "Menu #" + menuId))
                            .averageRating(roundTwoDecimals(avg != null ? avg : 0.0))
                            .reviewCount(count)
                            .build();
                })
                .sorted((a, b) -> Double.compare(b.getAverageRating(), a.getAverageRating()))
                .toList();

        return AverageRatingResponse.builder()
                .overallAverageRating(roundTwoDecimals(overallAverage))
                .totalReviewsCount(allReviews.size())
                .starDistribution(starDistribution)
                .menuItemRatings(itemRatings)
                .build();
    }

    // =========================================================================
    // #186: DAILY / MONTHLY REVENUE TRENDS
    // =========================================================================
    @Override
    public RevenueTrendsResponse getRevenueTrends(String period, int limit) {
        String normalizedPeriod = (period == null || period.isBlank()) ? "DAILY" : period.trim().toUpperCase();
        int safeLimit = Math.max(1, Math.min(limit, 36));

        List<Order> validOrders = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED && o.getOrderDate() != null)
                .toList();

        List<RevenueTrendsResponse.TrendPoint> dataPoints = new ArrayList<>();

        if ("MONTHLY".equals(normalizedPeriod)) {
            YearMonth currentMonth = YearMonth.now(IST_ZONE);
            for (int i = safeLimit - 1; i >= 0; i--) {
                YearMonth ym = currentMonth.minusMonths(i);
                List<Order> monthOrders = validOrders.stream()
                        .filter(o -> YearMonth.from(o.getOrderDate()).equals(ym))
                        .toList();

                BigDecimal revenue = monthOrders.stream()
                        .map(o -> safeAmount(o.getTotalAmount()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                dataPoints.add(RevenueTrendsResponse.TrendPoint.builder()
                        .label(ym.toString())
                        .orderCount(monthOrders.size())
                        .revenue(revenue)
                        .build());
            }
        } else {
            normalizedPeriod = "DAILY";
            LocalDate today = LocalDate.now(IST_ZONE);
            for (int i = safeLimit - 1; i >= 0; i--) {
                LocalDate day = today.minusDays(i);
                List<Order> dayOrders = validOrders.stream()
                        .filter(o -> o.getOrderDate().toLocalDate().equals(day))
                        .toList();

                BigDecimal revenue = dayOrders.stream()
                        .map(o -> safeAmount(o.getTotalAmount()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                dataPoints.add(RevenueTrendsResponse.TrendPoint.builder()
                        .label(day.toString())
                        .orderCount(dayOrders.size())
                        .revenue(revenue)
                        .build());
            }
        }

        return RevenueTrendsResponse.builder()
                .granularity(normalizedPeriod)
                .pointsCount(dataPoints.size())
                .trends(dataPoints)
                .build();
    }

    // =========================================================================
    // #187: TOP SELLING ITEMS
    // =========================================================================
    @Override
    public TopSellingItemsResponse getTopSellingItems(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));

        List<Order> completedOrActiveOrders = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .toList();

        Map<String, Integer> quantityByItem = new HashMap<>();
        Map<String, BigDecimal> revenueByItem = new HashMap<>();
        Map<String, Long> menuIdByItem = new HashMap<>();

        for (Order order : completedOrActiveOrders) {
            if (order.getItems() == null) continue;
            for (OrderItem item : order.getItems()) {
                String name = item.getItemName();
                int qty = item.getQuantity() != null ? item.getQuantity() : 0;
                BigDecimal lineTotal = safeAmount(item.getTotalPrice());

                quantityByItem.merge(name, qty, Integer::sum);
                revenueByItem.merge(name, lineTotal, BigDecimal::add);
                if (item.getMenu() != null) {
                    menuIdByItem.putIfAbsent(name, item.getMenu().getId());
                }
            }
        }

        List<TopSellingItemsResponse.TopItemEntry> rankedItems = quantityByItem.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(safeLimit)
                .map(entry -> {
                    String name = entry.getKey();
                    return TopSellingItemsResponse.TopItemEntry.builder()
                            .menuId(menuIdByItem.get(name))
                            .itemName(name)
                            .unitsSold(entry.getValue())
                            .totalRevenue(revenueByItem.getOrDefault(name, BigDecimal.ZERO))
                            .build();
                })
                .toList();

        return TopSellingItemsResponse.builder()
                .topLimit(safeLimit)
                .distinctItemsSold(quantityByItem.size())
                .topSellingItems(rankedItems)
                .build();
    }

    // =========================================================================
    // #188: PEAK HOURS GRAPH
    // =========================================================================
    @Override
    public PeakHoursResponse getPeakHoursAnalytics(LocalDate date) {
        List<Order> validOrders = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED && o.getOrderDate() != null)
                .filter(o -> date == null || o.getOrderDate().toLocalDate().equals(date))
                .toList();

        Map<Integer, Long> countByHour = validOrders.stream()
                .collect(Collectors.groupingBy(o -> o.getOrderDate().getHour(), Collectors.counting()));

        Map<Integer, BigDecimal> revenueByHour = new HashMap<>();
        for (Order o : validOrders) {
            int hour = o.getOrderDate().getHour();
            revenueByHour.merge(hour, safeAmount(o.getTotalAmount()), BigDecimal::add);
        }

        List<PeakHoursResponse.HourlySlot> hourlySeries = new ArrayList<>();
        DateTimeFormatter timeFormatter =
                DateTimeFormatter.ofPattern("hh:mm a", java.util.Locale.ENGLISH);
        int peakHour = 0;
        long maxOrders = 0;

        for (int hour = 0; hour < 24; hour++) {
            long count = countByHour.getOrDefault(hour, 0L);
            if (count > maxOrders) {
                maxOrders = count;
                peakHour = hour;
            }
            hourlySeries.add(PeakHoursResponse.HourlySlot.builder()
                    .hour(hour)
                    .timeSlot(LocalTime.of(hour, 0).format(timeFormatter)
                            + " - "
                            + LocalTime.of(hour, 59).format(timeFormatter))
                    .orderCount(count)
                    .revenue(revenueByHour.getOrDefault(hour, BigDecimal.ZERO))
                    .build());
        }

        return PeakHoursResponse.builder()
                .scope(date != null ? date.toString() : "ALL_DAYS_AGGREGATED")
                .peakHourSlot(maxOrders == 0
                        ? "NO ORDERS"
                        : LocalTime.of(peakHour, 0).format(timeFormatter)
                            + " - "
                            + LocalTime.of(peakHour, 59).format(timeFormatter))
                .peakHourOrderCount(maxOrders)
                .hourlyDistribution(hourlySeries)
                .build();
    }

    // =========================================================================
    // #189: STAFF ATTENDANCE & SHIFT
    // =========================================================================
    @Override
    @Transactional
    public StaffShiftAttendance recordStaffShiftAttendance(StaffShiftRequest request) {
        StaffShiftAttendance record = StaffShiftAttendance.builder()
                .staffName(request.getStaffName().trim())
                .staffRole(request.getStaffRole().trim().toUpperCase())
                .shiftDate(request.getShiftDate() != null ? request.getShiftDate() : LocalDate.now(IST_ZONE))
                .shiftType(request.getShiftType())
                .checkInTime(request.getCheckInTime() != null ? request.getCheckInTime() : LocalTime.now(IST_ZONE))
                .checkOutTime(request.getCheckOutTime())
                .status(request.getStatus() != null ? request.getStatus() : AttendanceStatus.PRESENT)
                .notes(request.getNotes())
                .build();
        return staffShiftAttendanceRepository.save(record);
    }

    @Override
    public StaffAttendanceShiftResponse getStaffAttendanceAndShiftSummary(LocalDate date) {
        LocalDate targetDate = (date != null) ? date : LocalDate.now(IST_ZONE);
        List<StaffShiftAttendance> shifts = staffShiftAttendanceRepository
                .findByShiftDateOrderByShiftTypeAscStaffNameAsc(targetDate);

        long presentCount = shifts.stream()
                .filter(s -> s.getStatus() == AttendanceStatus.PRESENT || s.getStatus() == AttendanceStatus.LATE)
                .count();
        long absentOrLeaveCount = shifts.stream()
                .filter(s -> s.getStatus() == AttendanceStatus.ABSENT || s.getStatus() == AttendanceStatus.ON_LEAVE)
                .count();

        LocalDateTime start = targetDate.atStartOfDay();
        LocalDateTime end = targetDate.atTime(LocalTime.MAX);
        Map<String, Long> ticketsHandledByChef = kitchenTicketRepository
                .findByCreatedAtBetweenOrderByCreatedAtDesc(start, end).stream()
                .filter(t -> t.getAssignedChef() != null && !t.getAssignedChef().isBlank())
                .collect(Collectors.groupingBy(KitchenTicket::getAssignedChef, Collectors.counting()));

        return StaffAttendanceShiftResponse.builder()
                .date(targetDate)
                .totalScheduledStaff(shifts.size())
                .presentStaffCount(presentCount)
                .absentOrOnLeaveCount(absentOrLeaveCount)
                .shiftRoster(shifts)
                .activeKitchenChefWorkload(ticketsHandledByChef)
                .build();
    }

    // =========================================================================
    // #190: LOW STOCK INVENTORY ALERTS
    // =========================================================================
    @Override
    @Transactional
    public InventoryItem upsertInventoryItem(InventoryStockRequest request) {
        InventoryItem item = inventoryItemRepository.findByItemNameIgnoreCase(request.getItemName().trim())
                .orElse(InventoryItem.builder().itemName(request.getItemName().trim()).build());

        item.setCategory(request.getCategory().trim().toUpperCase());
        item.setCurrentQuantity(request.getCurrentQuantity());
        item.setReorderLevel(request.getReorderLevel());
        item.setUnit(request.getUnit().trim().toUpperCase());
        item.setSupplierName(request.getSupplierName());
        return inventoryItemRepository.save(item);
    }

    @Override
    public InventoryAlertResponse getLowStockInventoryAlerts() {
        List<InventoryItem> allItems = inventoryItemRepository.findAll();
        List<InventoryItem> lowStockItems = inventoryItemRepository.findLowStockItems();

        List<InventoryAlertResponse.StockAlertItem> alerts = lowStockItems.stream()
                .map(item -> {
                    boolean outOfStock = item.getCurrentQuantity().compareTo(BigDecimal.ZERO) <= 0;
                    return InventoryAlertResponse.StockAlertItem.builder()
                            .id(item.getId())
                            .itemName(item.getItemName())
                            .category(item.getCategory())
                            .currentQuantity(item.getCurrentQuantity())
                            .reorderLevel(item.getReorderLevel())
                            .unit(item.getUnit())
                            .severity(outOfStock ? "CRITICAL_OUT_OF_STOCK" : "LOW_STOCK_WARNING")
                            .supplierName(item.getSupplierName())
                            .build();
                })
                .toList();

        List<String> outOfStockDishes = menuRepository.findByActiveTrue().stream()
                .filter(m -> Boolean.TRUE.equals(m.getOutOfStock()) || Boolean.FALSE.equals(m.getAvailable()))
                .map(Menu::getName)
                .toList();

        return InventoryAlertResponse.builder()
                .totalTrackedInventoryItems(allItems.size())
                .lowStockAlertCount(alerts.size())
                .lowStockAlerts(alerts)
                .unavailableMenuDishes(outOfStockDishes)
                .build();
    }

    // =========================================================================
    // #191: DAILY EXPENSE TRACKER
    // =========================================================================
    @Override
    @Transactional
    public DailyExpense logDailyExpense(DailyExpenseRequest request) {
        String currentUserEmail = getCurrentAuthenticatedUsername();
        DailyExpense expense = DailyExpense.builder()
                .title(request.getTitle().trim())
                .category(request.getCategory())
                .amount(request.getAmount())
                .expenseDate(request.getExpenseDate() != null ? request.getExpenseDate() : LocalDate.now(IST_ZONE))
                .paymentMode(request.getPaymentMode() != null ? request.getPaymentMode().toUpperCase() : "UPI")
                .recordedBy(currentUserEmail)
                .notes(request.getNotes())
                .build();
        return dailyExpenseRepository.save(expense);
    }

    @Override
    public ExpenseSummaryResponse getExpensesSummary(LocalDate startDate, LocalDate endDate) {
        LocalDate end = (endDate != null) ? endDate : LocalDate.now(IST_ZONE);
        LocalDate start = (startDate != null) ? startDate : end;

        List<DailyExpense> expenses = dailyExpenseRepository
                .findByExpenseDateBetweenOrderByExpenseDateDescCreatedAtDesc(start, end);

        BigDecimal totalExpense = expenses.stream()
                .map(e -> safeAmount(e.getAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> categoryTotals = new LinkedHashMap<>();
        for (DailyExpense e : expenses) {
            categoryTotals.merge(e.getCategory().name(), safeAmount(e.getAmount()), BigDecimal::add);
        }

        return ExpenseSummaryResponse.builder()
                .startDate(start)
                .endDate(end)
                .expenseCount(expenses.size())
                .totalExpenseAmount(totalExpense)
                .categoryBreakdown(categoryTotals)
                .expenses(expenses)
                .build();
    }

    // =========================================================================
    // #192: PROFIT & LOSS SUMMARY
    // =========================================================================
    @Override
    public ProfitLossResponse getProfitAndLossSummary(LocalDate startDate, LocalDate endDate) {
        LocalDate end = (endDate != null) ? endDate : LocalDate.now(IST_ZONE);
        LocalDate start = (startDate != null) ? startDate : end.withDayOfMonth(1);

        List<Order> periodOrders = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .filter(o -> isWithinDateRange(o.getOrderDate(), start, end))
                .toList();

        BigDecimal grossRevenue = periodOrders.stream()
                .map(o -> safeAmount(o.getTotalAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal taxLiability = periodOrders.stream()
                .map(o -> safeAmount(o.getTaxAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal refunds = paymentTransactionRepository.findAll().stream()
                .filter(p -> isWithinDateRange(p.getCreatedAt(), start, end))
                .map(p -> safeAmount(p.getTotalRefundedAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netSalesRevenue = grossRevenue.subtract(taxLiability).subtract(refunds);

        List<DailyExpense> periodExpenses = dailyExpenseRepository
                .findByExpenseDateBetweenOrderByExpenseDateDescCreatedAtDesc(start, end);

        BigDecimal totalOperationalExpenses = periodExpenses.stream()
                .map(e -> safeAmount(e.getAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netProfitOrLoss = netSalesRevenue.subtract(totalOperationalExpenses);
        double profitMarginPct = netSalesRevenue.compareTo(BigDecimal.ZERO) > 0
                ? roundTwoDecimals(netProfitOrLoss.multiply(BigDecimal.valueOf(100))
                        .divide(netSalesRevenue, 4, RoundingMode.HALF_UP).doubleValue())
                : 0.0;

        return ProfitLossResponse.builder()
                .periodStart(start)
                .periodEnd(end)
                .grossRevenue(grossRevenue)
                .gstCollected(taxLiability)
                .refundsIssued(refunds)
                .netSalesRevenue(netSalesRevenue)
                .totalOperationalExpenses(totalOperationalExpenses)
                .netProfitOrLoss(netProfitOrLoss)
                .status(netProfitOrLoss.compareTo(BigDecimal.ZERO) >= 0 ? "PROFIT" : "LOSS")
                .netProfitMarginPercentage(profitMarginPct)
                .build();
    }

    // =========================================================================
    // #193: CUSTOMER FEEDBACK FEED
    // =========================================================================
    @Override
    public CustomerFeedbackFeedResponse getCustomerFeedbackFeed(Integer maxRating, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 100));

        List<MenuReview> reviews = menuReviewRepository.findAll().stream()
                .filter(r -> maxRating == null || r.getRating() <= maxRating)
                .sorted(Comparator.comparing(MenuReview::getCreatedAt).reversed())
                .limit(safeLimit)
                .toList();

        List<CustomerFeedbackFeedResponse.FeedbackEntry> feed = reviews.stream()
                .map(r -> CustomerFeedbackFeedResponse.FeedbackEntry.builder()
                        .reviewId(r.getId())
                        .menuId(r.getMenu().getId())
                        .menuItemName(r.getMenu().getName())
                        .customerId(r.getCustomer().getId())
                        .customerName(r.getCustomer().getFirstName() + " " + r.getCustomer().getLastName())
                        .rating(r.getRating())
                        .reviewText(r.getReview())
                        .sentiment(r.getRating() >= 4 ? "POSITIVE" : (r.getRating() == 3 ? "NEUTRAL" : "NEEDS_ATTENTION"))
                        .submittedAt(r.getCreatedAt())
                        .build())
                .toList();

        return CustomerFeedbackFeedResponse.builder()
                .filterMaxRating(maxRating != null ? maxRating.toString() : "ALL")
                .returnedCount(feed.size())
                .feedbackFeed(feed)
                .build();
    }

    // =========================================================================
    // #194: CUSTOMER SUPPORT TICKETS
    // =========================================================================
    @Override
    @Transactional
    public SupportTicket createSupportTicket(SupportTicketRequest request) {
        String ticketNumber = "SUP-" + System.currentTimeMillis();
        SupportTicket ticket = SupportTicket.builder()
                .ticketNumber(ticketNumber)
                .customerName(request.getCustomerName().trim())
                .customerEmail(request.getCustomerEmail().trim())
                .customerPhone(request.getCustomerPhone())
                .referenceOrderId(request.getReferenceOrderId())
                .subject(request.getSubject().trim())
                .description(request.getDescription().trim())
                .priority(request.getPriority() != null ? request.getPriority() : TicketPriority.MEDIUM)
                .status(TicketStatus.OPEN)
                .assignedTo(request.getAssignedTo())
                .build();
        return supportTicketRepository.save(ticket);
    }

    @Override
    public SupportTicketListResponse getSupportTickets(TicketStatus status) {
        List<SupportTicket> tickets = (status != null)
                ? supportTicketRepository.findByStatusOrderByCreatedAtDesc(status)
                : supportTicketRepository.findAllByOrderByCreatedAtDesc();

        return SupportTicketListResponse.builder()
                .openCount(supportTicketRepository.countByStatus(TicketStatus.OPEN))
                .inProgressCount(supportTicketRepository.countByStatus(TicketStatus.IN_PROGRESS))
                .resolvedCount(supportTicketRepository.countByStatus(TicketStatus.RESOLVED))
                .totalMatchingTickets(tickets.size())
                .tickets(tickets)
                .build();
    }

    @Override
    @Transactional
    public SupportTicket updateSupportTicketStatus(Long ticketId, TicketStatusUpdateRequest request) {
        SupportTicket ticket = supportTicketRepository.findById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Support ticket not found with ID: " + ticketId));

        ticket.setStatus(request.getStatus());
        if (request.getAssignedTo() != null && !request.getAssignedTo().isBlank()) {
            ticket.setAssignedTo(request.getAssignedTo().trim());
        }
        if (request.getResolutionNotes() != null) {
            ticket.setResolutionNotes(request.getResolutionNotes().trim());
        }
        if (request.getStatus() == TicketStatus.RESOLVED || request.getStatus() == TicketStatus.CLOSED) {
            ticket.setResolvedAt(LocalDateTime.now(IST_ZONE));
        }
        return supportTicketRepository.save(ticket);
    }

    // =========================================================================
    // #195: DELIVERY PERFORMANCE
    // =========================================================================
    @Override
    public DeliveryPerformanceResponse getDeliveryPerformanceMetrics() {
        List<Order> deliveryOrders = orderRepository.findAll().stream()
                .filter(o -> o.getDeliveryAddress() != null && !o.getDeliveryAddress().isBlank())
                .toList();

        long totalDeliveries = deliveryOrders.size();
        long delivered = deliveryOrders.stream().filter(o -> o.getStatus() == OrderStatus.DELIVERED).count();
        long inTransit = deliveryOrders.stream().filter(o -> o.getStatus() == OrderStatus.OUT_FOR_DELIVERY).count();
        long cancelled = deliveryOrders.stream().filter(o -> o.getStatus() == OrderStatus.CANCELLED).count();

        double completionRatePct = totalDeliveries > 0
                ? roundTwoDecimals((delivered * 100.0) / totalDeliveries)
                : 0.0;

        BigDecimal totalDeliveryFeesCollected = deliveryOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .map(o -> safeAmount(o.getDeliveryCharge()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalDeliveredOrderValue = deliveryOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.DELIVERED)
                .map(o -> safeAmount(o.getTotalAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return DeliveryPerformanceResponse.builder()
                .totalDeliveryOrders(totalDeliveries)
                .successfullyDelivered(delivered)
                .currentlyOutForDelivery(inTransit)
                .cancelledDeliveries(cancelled)
                .deliveryCompletionRatePercentage(completionRatePct)
                .totalDeliveryFeesCollected(totalDeliveryFeesCollected)
                .deliveredOrdersGrossValue(totalDeliveredOrderValue)
                .build();
    }

    // =========================================================================
    // #196: KITCHEN EFFICIENCY
    // =========================================================================
    @Override
    public KitchenEfficiencyResponse getKitchenEfficiencyMetrics() {
        List<KitchenTicket> allTickets = kitchenTicketRepository.findAll();

        long totalTickets = allTickets.size();
        long completedTickets = allTickets.stream()
                .filter(t -> t.getStatus() == KitchenOrderStatus.SERVED
                        || t.getStatus() == KitchenOrderStatus.PACKED
                        || t.getStatus() == KitchenOrderStatus.READY)
                .count();

        // Evaluate preparation SLA at a single IST reference time.
        LocalDateTime now = LocalDateTime.now(IST_ZONE);
        List<KitchenTicket> evaluatedTickets = allTickets.stream()
                .filter(t -> preparationSlaOutcome(t, now) != null)
                .toList();
        long slaBreachedCount = evaluatedTickets.stream()
                .filter(t -> Boolean.TRUE.equals(preparationSlaOutcome(t, now)))
                .count();

        double slaCompliancePct = evaluatedTickets.isEmpty() ? 100.0
                : roundTwoDecimals((evaluatedTickets.size() - slaBreachedCount)
                        * 100.0 / evaluatedTickets.size());

        double avgActualPrepMinutes = allTickets.stream()
                .filter(t -> t.getActualPrepMinutes() != null && t.getActualPrepMinutes() > 0)
                .mapToLong(KitchenTicket::getActualPrepMinutes)
                .average()
                .orElse(0.0);

        double avgEstimatedPrepMinutes = allTickets.stream()
                .mapToInt(KitchenTicket::getEstimatedPrepMinutes)
                .average()
                .orElse(20.0);

        Map<String, Long> stationLoad = allTickets.stream()
                .collect(Collectors.groupingBy(t -> t.getStation().name(), Collectors.counting()));

        return KitchenEfficiencyResponse.builder()
                .totalKitchenTickets(totalTickets)
                .completedOrReadyTickets(completedTickets)
                .slaBreachedTickets(slaBreachedCount)
                .slaCompliancePercentage(slaCompliancePct)
                .averageEstimatedPrepMinutes(roundTwoDecimals(avgEstimatedPrepMinutes))
                .averageActualPrepMinutes(roundTwoDecimals(avgActualPrepMinutes))
                .stationWiseTicketDistribution(stationLoad)
                .build();
    }

    // =========================================================================
    // #197: EXPORT REPORTS (PDF / CSV)
    // =========================================================================
    @Override
    public byte[] exportManagerReport(String format, LocalDate startDate, LocalDate endDate) {
        LocalDate end = (endDate != null) ? endDate : LocalDate.now(IST_ZONE);
        LocalDate start = (startDate != null) ? startDate : end.withDayOfMonth(1);

        ProfitLossResponse pnl = getProfitAndLossSummary(start, end);
        TotalRevenueResponse revenue = getTotalRevenueSummary(start, end);
        DailyOrdersResponse dailyOrders = getDailyOrdersSummary(end);
        KitchenEfficiencyResponse kitchen = getKitchenEfficiencyMetrics();

        if ("CSV".equalsIgnoreCase(format)) {
            StringBuilder csv = new StringBuilder();
            csv.append("Godavari's Kitchen - Restaurant Manager Executive Report\n");
            csv.append("Period,").append(start).append(" to ").append(end).append("\n\n");
            csv.append("Metric,Value\n");
            csv.append("Gross Revenue (INR),").append(pnl.getGrossRevenue()).append("\n");
            csv.append("Captured Payment Gateway Revenue (INR),").append(revenue.getCapturedPaymentGatewayRevenue()).append("\n");
            csv.append("GST Collected (INR),").append(pnl.getGstCollected()).append("\n");
            csv.append("Refunds Issued (INR),").append(pnl.getRefundsIssued()).append("\n");
            csv.append("Net Sales Revenue (INR),").append(pnl.getNetSalesRevenue()).append("\n");
            csv.append("Total Operational Expenses (INR),").append(pnl.getTotalOperationalExpenses()).append("\n");
            csv.append("Net Profit / Loss (INR),").append(pnl.getNetProfitOrLoss()).append("\n");
            csv.append("Net Profit Margin (%),").append(pnl.getNetProfitMarginPercentage()).append("\n");
            csv.append("Orders Today,").append(dailyOrders.getTotalDailyOrders()).append("\n");
            csv.append("Kitchen SLA Compliance (%),").append(kitchen.getSlaCompliancePercentage()).append("\n");
            return csv.toString().getBytes(StandardCharsets.UTF_8);
        }

        List<String> reportLines = List.of(
                "GODAVARI'S KITCHEN - MANAGER EXECUTIVE REPORT",
                "Period: " + start + " to " + end + " | Generated: "
                        + LocalDateTime.now(IST_ZONE).format(DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a", java.util.Locale.ENGLISH)),
                "------------------------------------------------------------------",
                "Gross Revenue (INR)              : " + pnl.getGrossRevenue(),
                "Captured Gateway Revenue (INR)  : " + revenue.getCapturedPaymentGatewayRevenue(),
                "GST Collected (INR)              : " + pnl.getGstCollected(),
                "Refunds Issued (INR)             : " + pnl.getRefundsIssued(),
                "Net Sales Revenue (INR)          : " + pnl.getNetSalesRevenue(),
                "Total Operational Expenses (INR) : " + pnl.getTotalOperationalExpenses(),
                "Net Profit / Loss (INR)          : " + pnl.getNetProfitOrLoss() + " (" + pnl.getStatus() + ")",
                "Net Profit Margin (%)            : " + pnl.getNetProfitMarginPercentage() + "%",
                "Orders Count (" + end + ")      : " + dailyOrders.getTotalDailyOrders(),
                "Kitchen SLA Compliance (%)       : " + kitchen.getSlaCompliancePercentage() + "%",
                "Avg Kitchen Prep Time (mins)     : " + kitchen.getAverageActualPrepMinutes()
        );

        return buildSimplePdfBytes(reportLines);
    }

    // =========================================================================
    // #198: DAILY / WEEKLY / MONTHLY REVENUE COMPARISON
    // =========================================================================
    @Override
    public RevenueComparisonResponse getRevenueComparison(String timeframe) {
        String mode = (timeframe == null || timeframe.isBlank()) ? "DAILY" : timeframe.trim().toUpperCase();
        LocalDate today = LocalDate.now(IST_ZONE);

        LocalDate currentStart;
        LocalDate currentEnd;
        LocalDate previousStart;
        LocalDate previousEnd;

        switch (mode) {
            case "WEEKLY" -> {
                currentStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                currentEnd = today;
                previousStart = currentStart.minusWeeks(1);
                previousEnd = currentStart.minusDays(1);
            }
            case "MONTHLY" -> {
                currentStart = today.withDayOfMonth(1);
                currentEnd = today;
                YearMonth lastMonth = YearMonth.from(today).minusMonths(1);
                previousStart = lastMonth.atDay(1);
                previousEnd = lastMonth.atEndOfMonth();
            }
            default -> {
                mode = "DAILY";
                currentStart = today;
                currentEnd = today;
                previousStart = today.minusDays(1);
                previousEnd = today.minusDays(1);
            }
        }

        List<Order> validOrders = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED && o.getOrderDate() != null)
                .toList();

        List<Order> currentOrders = validOrders.stream()
                .filter(o -> isWithinDateRange(o.getOrderDate(), currentStart, currentEnd))
                .toList();
        List<Order> previousOrders = validOrders.stream()
                .filter(o -> isWithinDateRange(o.getOrderDate(), previousStart, previousEnd))
                .toList();

        BigDecimal currentRevenue = currentOrders.stream()
                .map(o -> safeAmount(o.getTotalAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal previousRevenue = previousOrders.stream()
                .map(o -> safeAmount(o.getTotalAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal absoluteDelta = currentRevenue.subtract(previousRevenue);
        double growthPct = previousRevenue.compareTo(BigDecimal.ZERO) > 0
                ? roundTwoDecimals(absoluteDelta.multiply(BigDecimal.valueOf(100))
                        .divide(previousRevenue, 4, RoundingMode.HALF_UP).doubleValue())
                : (currentRevenue.compareTo(BigDecimal.ZERO) > 0 ? 100.0 : 0.0);

        return RevenueComparisonResponse.builder()
                .comparisonTimeframe(mode)
                .currentPeriod(currentStart + " to " + currentEnd)
                .currentPeriodOrders(currentOrders.size())
                .currentPeriodRevenue(currentRevenue)
                .previousPeriod(previousStart + " to " + previousEnd)
                .previousPeriodOrders(previousOrders.size())
                .previousPeriodRevenue(previousRevenue)
                .revenueDifference(absoluteDelta)
                .percentageChange(growthPct)
                .trendDirection(absoluteDelta.signum() > 0 ? "UP" : absoluteDelta.signum() < 0 ? "DOWN" : "NO CHANGE")
                .build();
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================
    // true = breached, false = completed on time, null = not yet evaluable.
    private Boolean preparationSlaOutcome(KitchenTicket ticket, LocalDateTime now) {
        KitchenOrderStatus status = ticket.getStatus();
        LocalDateTime deadline = ticket.getEstimatedCompletionAt();
        if (status == null || status == KitchenOrderStatus.CANCELLED || deadline == null) {
            return null;
        }
        if (ticket.getReadyAt() != null) {
            return ticket.getReadyAt().isAfter(deadline);
        }
        // Legacy completed tickets without a ready timestamp cannot reliably
        // establish preparation SLA from packing or serving timestamps.
        if (status == KitchenOrderStatus.READY || status == KitchenOrderStatus.PACKED
                || status == KitchenOrderStatus.SERVED) {
            return null;
        }
        if (status == KitchenOrderStatus.NEW || status == KitchenOrderStatus.ACCEPTED
                || status == KitchenOrderStatus.PREPARING) {
            return now.isAfter(deadline) ? Boolean.TRUE : null;
        }
        return null;
    }

    private boolean isWithinDateRange(LocalDateTime dateTime, LocalDate start, LocalDate end) {
        if (dateTime == null) return false;
        LocalDate d = dateTime.toLocalDate();
        if (start != null && d.isBefore(start)) return false;
        if (end != null && d.isAfter(end)) return false;
        return true;
    }

    private boolean isGatewayMode(PaymentMode mode) {
        return mode == PaymentMode.RAZORPAY_UPI
                || mode == PaymentMode.RAZORPAY_CARD
                || mode == PaymentMode.RAZORPAY_NETBANKING
                || mode == PaymentMode.RAZORPAY_WALLET;
    }

    private BigDecimal capturedGatewayAmount(PaymentTransaction payment) {
        BigDecimal paid = safeAmount(payment.getAmountPaid()).max(BigDecimal.ZERO);
        if (payment.getInstallments() == null || payment.getInstallments().isEmpty()) {
            return isGatewayMode(payment.getPaymentMode()) ? paid : BigDecimal.ZERO;
        }
        BigDecimal recorded = BigDecimal.ZERO;
        BigDecimal gateway = BigDecimal.ZERO;
        for (var installment : payment.getInstallments()) {
            if (installment.getStatus() != PaymentStatus.CAPTURED
                    && installment.getStatus() != PaymentStatus.PAID) continue;
            BigDecimal amount = safeAmount(installment.getAmount());
            if (amount.signum() <= 0) continue;
            recorded = recorded.add(amount);
            if (isGatewayMode(installment.getPaymentMode())) {
                gateway = gateway.add(amount);
            }
        }
        // Do not attribute unclassified or inconsistent amounts to the gateway.
        return recorded.compareTo(paid) > 0 ? BigDecimal.ZERO : gateway;
    }

    private BigDecimal safeAmount(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    private double roundTwoDecimals(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private String getCurrentAuthenticatedUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.getName() != null) ? auth.getName() : "MANAGER";
    }

    private byte[] buildSimplePdfBytes(List<String> lines) {
        StringBuilder content = new StringBuilder("BT\n/F1 11 Tf\n45 780 Td\n16 TL\n");
        for (int i = 0; i < lines.size(); i++) {
            String escaped = lines.get(i)
                    .replace("\\", "\\\\")
                    .replace("(", "\\(")
                    .replace(")", "\\)");
            if (i == 0) {
                content.append("(").append(escaped).append(") Tj\n");
            } else {
                content.append("T* (").append(escaped).append(") Tj\n");
            }
        }
        content.append("ET\n");

        byte[] contentBytes = content.toString().getBytes(StandardCharsets.US_ASCII);
        List<Integer> offsets = new ArrayList<>();
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        writeAscii(out, "%PDF-1.4\n");

        offsets.add(out.size());
        writeAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                + "/Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "4 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
        out.write(contentBytes, 0, contentBytes.length);
        writeAscii(out, "endstream\nendobj\n");

        offsets.add(out.size());
        writeAscii(out, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>\nendobj\n");

        int xrefPos = out.size();
        writeAscii(out, "xref\n0 6\n0000000000 65535 f \n");
        for (int offset : offsets) {
            writeAscii(out, String.format("%010d 00000 n \n", offset));
        }
        writeAscii(out, "trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF");
        return out.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.US_ASCII);
        out.write(bytes, 0, bytes.length);
    }
}