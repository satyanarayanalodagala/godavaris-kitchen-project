package com.godavariskitchen.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.GuestCountValidationRequest;
import com.godavariskitchen.dto.request.ReserveTableRequest;
import com.godavariskitchen.dto.response.GuestCountValidationResponse;
import com.godavariskitchen.dto.response.ReservationCalendarDayDto;
import com.godavariskitchen.dto.response.ReservationCalendarResponse;
import com.godavariskitchen.dto.response.ReservationCapacityResponse;
import com.godavariskitchen.dto.response.ReservationQrResponse;
import com.godavariskitchen.dto.response.ReservationReminderResponse;
import com.godavariskitchen.dto.response.ReserveTableResponse;
import com.godavariskitchen.dto.response.TimeSlotResponse;
import com.godavariskitchen.entity.ReserveTable;
import com.godavariskitchen.entity.RestaurantTable;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.enums.TableStatus;
import com.godavariskitchen.enums.TableType;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.ReserveTableRepository;
import com.godavariskitchen.repository.RestaurantTableRepository;
import com.godavariskitchen.service.ReserveTableService;
import com.godavariskitchen.service.RestaurantTableService;
import com.godavariskitchen.util.QrCodeGeneratorService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ReserveTableServiceImpl implements ReserveTableService {

    private final ReserveTableRepository reserveTableRepository;
    private final RestaurantTableService restaurantTableService;
    private final RestaurantTableRepository restaurantTableRepository;
    private final QrCodeGeneratorService qrCodeGeneratorService;
    private final ReservationSyncService sync;
    private final jakarta.persistence.EntityManager entityManager;
    private final com.godavariskitchen.repository.DineInOrderRepository dineInOrderRepository;
    private final com.godavariskitchen.repository.PaymentTransactionRepository paymentRepository;

    private static final DateTimeFormatter INDIAN_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private static final int DINING_DURATION_MINUTES = 90;
    private static final int MAX_STANDARD_ONLINE_GUESTS = 20;

    // ==========================================
    // 1. FEATURE #91: CREATE RESERVATION
    // ==========================================
    @Override
    public ReserveTableResponse createReserveTable(ReserveTableRequest request) {

        com.godavariskitchen.security.CustomerScope.requireOwner(request.getCustomerId());
        LocalDate resDate = request.getReservationDate();
        LocalTime resTime = request.getReservationTime();
        if (resDate == null || resTime == null) {
            throw new IllegalArgumentException("Reservation date and time are required.");
        }

        if (LocalDateTime.of(resDate, resTime).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Cannot book a reservation for a past time slot today");
        }

        boolean isLunch = !resTime.isBefore(LocalTime.of(12, 0)) && !resTime.isAfter(LocalTime.of(15, 30));
        boolean isDinner = !resTime.isBefore(LocalTime.of(19, 0)) && !resTime.isAfter(LocalTime.of(22, 30));

        if ((!isLunch && !isDinner) || resTime.getMinute() % 30 != 0 || resTime.getSecond() != 0 || resTime.getNano() != 0) {
            throw new IllegalArgumentException(
                    "Reservation time must be within dining hours: Lunch (12:00 PM - 03:30 PM) or Dinner (07:00 PM - 10:30 PM)");
        }

        int adults = (request.getAdults() != null && request.getAdults() > 0)
                ? request.getAdults()
                : (request.getNumberOfGuests() != null ? request.getNumberOfGuests() : 2);
        int children = (request.getChildren() != null) ? request.getChildren() : 0;
        if (adults < 1 || children < 0 || children > MAX_STANDARD_ONLINE_GUESTS) {
            throw new IllegalArgumentException("At least one adult is required and children must be between 0 and 20.");
        }
        int totalGuests = adults + children;

        if (totalGuests > MAX_STANDARD_ONLINE_GUESTS) {
            throw new IllegalArgumentException(
                    "Online booking limited to " + MAX_STANDARD_ONLINE_GUESTS + " guests. Please contact our banquet desk.");
        }

        TableType requestedType = (request.getTableType() != null) ? request.getTableType() : TableType.STANDARD;

        sync.requireAvailable(request.getCustomerId(), LocalDateTime.of(resDate, resTime), null, null);
        RestaurantTable allocatedTable = chooseSlotTable(resDate, resTime, requestedType, totalGuests,
                request.getTableId(), null);
        // Do not silently switch selected types or create a booking for a fully booked slot.
        if (allocatedTable == null) throw new IllegalStateException("No matching table is available for the selected time.");

        ReservationStatus initialStatus = (allocatedTable != null) ? ReservationStatus.CONFIRMED : ReservationStatus.PENDING;
        Long tableId = (allocatedTable != null) ? allocatedTable.getId() : null;
        String assignedTableNumber = (allocatedTable != null) ? allocatedTable.getTableNumber() : null;

        ReserveTable reserveTable = ReserveTable.builder()
                .customerId(request.getCustomerId())
                .tableId(tableId)
                .tableType(requestedType)
                .reservationDate(resDate)
                .reservationTime(resTime)
                .numberOfGuests(totalGuests)
                .specialRequest(request.getSpecialRequest())
                .status(initialStatus)
                .build();

        reserveTable.setTableType(requestedType);

        if (allocatedTable != null) {
            if (allocatedTable.getStatus() == TableStatus.AVAILABLE) allocatedTable.setStatus(TableStatus.RESERVED);
            restaurantTableRepository.save(allocatedTable);
        }

        ReserveTable saved = reserveTableRepository.save(reserveTable);
        sync.copyToCustomer(saved, true);
        reserveTableRepository.flush();

        String displayTime = resTime.format(INDIAN_TIME_FORMATTER);
        String session = (resTime.getHour() < 17) ? "LUNCH" : "DINNER";
        boolean highChairRequired = children > 0;

        String message = (saved.getStatus() == ReservationStatus.CONFIRMED)
                ? "Reservation confirmed for " + totalGuests + " guests at " + displayTime + " (Table " + assignedTableNumber + ")."
                : "Reservation placed in PENDING status. Table allocation is undergoing host confirmation.";

        ReserveTableResponse response = mapToResponse(saved);
        response.setDisplayTime(displayTime);
        response.setMealSession(session);
        response.setAdults(adults);
        response.setChildren(children);
        response.setHighChairStaged(highChairRequired);
        response.setTableNumber(assignedTableNumber);
        response.setConfirmationMessage(message);

        return response;
    }

    private ReserveTable lockReservation(Long id) {
        ReserveTable reservation = entityManager.find(ReserveTable.class, id,
                jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if (reservation == null) {
            throw new ResourceNotFoundException("Reservation not found with ID: " + id);
        }
        entityManager.refresh(reservation, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        return reservation;
    }

    /** Lock all serviceable table rows in ID order before choosing an overlapping slot. */
    private RestaurantTable chooseSlotTable(LocalDate date, LocalTime time, TableType type,
            int guests, Long requestedId, Long excludedReservation) {
        List<RestaurantTable> tables = entityManager.createQuery(
                "select t from RestaurantTable t where t.active = true order by t.id", RestaurantTable.class)
                .setLockMode(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE).getResultList();
        List<ReserveTable> bookings = entityManager.createQuery(
                "select r from ReserveTable r where r.reservationDate = :day and r.status in :statuses", ReserveTable.class)
                .setParameter("day", date)
                .setParameter("statuses", List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED, ReservationStatus.CHECKED_IN))
                .setLockMode(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE).getResultList()
                .stream().filter(r -> !java.util.Objects.equals(r.getId(), excludedReservation))
                .filter(r -> r.getReservationTime() != null)
                .filter(r -> Math.abs(java.time.Duration.between(time, r.getReservationTime()).toMinutes()) < DINING_DURATION_MINUTES)
                .toList();
        TableType selected = type == null ? TableType.STANDARD : type;
        java.util.Set<Long> occupied = bookings.stream().map(ReserveTable::getTableId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        List<RestaurantTable> free = tables.stream()
                .filter(t -> t.getStatus() != TableStatus.OUT_OF_SERVICE)
                .filter(t -> t.getTableType() == selected)
                .filter(t -> !occupied.contains(t.getId()))
                .collect(Collectors.toCollection(ArrayList::new));
        // Account for pending/unallocated reservations the same way the slot query does.
        for (ReserveTable booking : bookings.stream().filter(r -> r.getTableId() == null)
                .filter(r -> (r.getTableType() == null ? TableType.STANDARD : r.getTableType()) == selected)
                .sorted(Comparator.comparingInt(ReserveTable::getNumberOfGuests).reversed()).toList()) {
            free.stream().filter(t -> t.getCapacity() >= booking.getNumberOfGuests())
                    .min(Comparator.comparingInt(RestaurantTable::getCapacity)).ifPresent(free::remove);
        }
        return free.stream().filter(t -> t.getCapacity() >= guests)
                .filter(t -> requestedId == null || requestedId.equals(t.getId()))
                .min(Comparator.comparingInt(RestaurantTable::getCapacity)).orElse(null);
    }

    private void releaseTableIfUnused(Long tableId, Long excludedId) {
        RestaurantTable table = entityManager.find(RestaurantTable.class, tableId,
                jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if (table == null || table.getStatus() != TableStatus.RESERVED) return;
        boolean otherBookings = reserveTableRepository.findByTableId(tableId).stream()
                .anyMatch(r -> !java.util.Objects.equals(r.getId(), excludedId)
                        && (r.getStatus() == ReservationStatus.PENDING || r.getStatus() == ReservationStatus.CONFIRMED
                            || r.getStatus() == ReservationStatus.CHECKED_IN));
        if (!otherBookings) table.setStatus(TableStatus.AVAILABLE);
    }

    // ==========================================
    // 2. FEATURE #86: AUTO TABLE ALLOCATION
    // ==========================================
    @Override
    public ReserveTableResponse autoAllocateTable(Long reservationId) {

        ReserveTable reservation = reserveTableRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserve table not found with ID: " + reservationId));

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Cannot allocate table for a CANCELLED reservation");
        }

        if (reservation.getStatus() == ReservationStatus.COMPLETED) {
            throw new IllegalStateException("Cannot allocate table for a COMPLETED reservation");
        }

        if (reservation.getStatus() == ReservationStatus.CHECKED_IN) {
            throw new IllegalStateException("Cannot reallocate an occupied reservation.");
        }
        RestaurantTable allocatedTable = chooseSlotTable(reservation.getReservationDate(),
                reservation.getReservationTime(), reservation.getTableType(), reservation.getNumberOfGuests(),
                reservation.getTableId(), reservation.getId());
        if (allocatedTable == null) throw new IllegalStateException("No matching table is available.");
        reservation.setTableId(allocatedTable.getId());
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setUpdatedAt(LocalDateTime.now());
        if (allocatedTable.getStatus() == TableStatus.AVAILABLE) allocatedTable.setStatus(TableStatus.RESERVED);
        restaurantTableRepository.save(allocatedTable);

        ReserveTable saved = reserveTableRepository.save(reservation);
        sync.copyToCustomer(saved);
        reserveTableRepository.flush();

        return mapToResponse(saved);
    }

    // ==========================================
    // 3. GET RESERVATION BY ID
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public ReserveTableResponse getReserveTableById(Long id) {

        ReserveTable reserveTable = reserveTableRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Reserve table not found with ID: " + id));
        com.godavariskitchen.security.CustomerScope.requireOwner(reserveTable.getCustomerId());

        return mapToResponse(reserveTable);
    }

    // ==========================================
    // 4. FEATURE #92: GLOBAL RESERVATION HISTORY
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public List<ReserveTableResponse> getAllReserveTables() {

        return reserveTableRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(ReserveTable::getReservationDate, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(ReserveTable::getReservationTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::mapToResponse)
                .toList();
    }

    // ==========================================
    // 5. FEATURE #92: CUSTOMER RESERVATION HISTORY
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public List<ReserveTableResponse> getReserveTablesByCustomerId(Long customerId) {
        com.godavariskitchen.security.CustomerScope.requireOwner(customerId);

        List<ReserveTable> records = reserveTableRepository
                .findByCustomerIdOrderByReservationDateDescReservationTimeDesc(customerId);

        if (records == null || records.isEmpty()) {
            records = reserveTableRepository.findByCustomerIdOrderByReservationDateDesc(customerId);
        }

        return records.stream()
                .map(this::mapToResponse)
                .toList();
    }

    // ==========================================
    // 6. FEATURE #93: MODIFY RESERVATION
    // ==========================================
    @Override
    public ReserveTableResponse updateReserveTable(Long id, ReserveTableRequest request) {

        ReserveTable reserveTable = lockReservation(id);

        if (reserveTable.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Cannot modify a CANCELLED reservation");
        }
        if (reserveTable.getStatus() == ReservationStatus.COMPLETED) {
            throw new IllegalStateException("Cannot modify a COMPLETED reservation");
        }

        com.godavariskitchen.security.CustomerScope.requireOwner(reserveTable.getCustomerId());
        if (!java.util.Objects.equals(reserveTable.getCustomerId(), request.getCustomerId())) {
            throw new IllegalArgumentException("Reservation customer cannot be changed.");
        }
        if (reserveTable.getStatus() == ReservationStatus.CHECKED_IN) throw new IllegalStateException("Cannot modify checked-in booking.");
        if (dineInOrderRepository.findByReservationIdOrderByCreatedAtDesc(id).stream()
                .anyMatch(o -> o.getStatus() != com.godavariskitchen.enums.DineInOrderStatus.CANCELLED)) {
            throw new IllegalStateException("Contact the restaurant to change a reservation with food pre-orders.");
        }
        LocalDate newDate = request.getReservationDate();
        LocalTime newTime = request.getReservationTime();
        if (newDate == null || newTime == null) {
            throw new IllegalArgumentException("Reservation date and time are required.");
        }

        if (LocalDateTime.of(newDate, newTime).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Cannot modify reservation to a past time slot today");
        }

        boolean isLunch = !newTime.isBefore(LocalTime.of(12, 0)) && !newTime.isAfter(LocalTime.of(15, 30));
        boolean isDinner = !newTime.isBefore(LocalTime.of(19, 0)) && !newTime.isAfter(LocalTime.of(22, 30));

        if ((!isLunch && !isDinner) || newTime.getMinute() % 30 != 0 || newTime.getSecond() != 0 || newTime.getNano() != 0) {
            throw new IllegalArgumentException(
                    "Reservation time must be within dining hours: Lunch (12:00 PM - 03:30 PM) or Dinner (07:00 PM - 10:30 PM)");
        }

        int adults = (request.getAdults() != null && request.getAdults() > 0)
                ? request.getAdults()
                : (request.getNumberOfGuests() != null ? request.getNumberOfGuests() : reserveTable.getNumberOfGuests());
        int children = (request.getChildren() != null) ? request.getChildren() : 0;
        if (adults < 1 || children < 0 || children > MAX_STANDARD_ONLINE_GUESTS) {
            throw new IllegalArgumentException("At least one adult is required and children must be between 0 and 20.");
        }
        int newTotalGuests = adults + children;

        if (newTotalGuests > MAX_STANDARD_ONLINE_GUESTS) {
            throw new IllegalArgumentException(
                    "Online booking limited to " + MAX_STANDARD_ONLINE_GUESTS + " guests. Please contact our banquet desk.");
        }

        TableType targetType = (request.getTableType() != null) ? request.getTableType() : reserveTable.getTableType();

        sync.requireAvailable(reserveTable.getCustomerId(), LocalDateTime.of(newDate, newTime),
                reserveTable.getCustomerReservationId(), id);
        Long oldTable = reserveTable.getTableId();
        RestaurantTable bestFit = chooseSlotTable(newDate, newTime, targetType, newTotalGuests,
                request.getTableId(), id);
        if (bestFit == null) throw new IllegalStateException("No matching table is available.");
        reserveTable.setTableId(bestFit.getId());
        reserveTable.setTableType(targetType);
        reserveTable.setReservationDate(newDate);
        reserveTable.setReservationTime(newTime);
        reserveTable.setNumberOfGuests(newTotalGuests);
        reserveTable.setSpecialRequest(request.getSpecialRequest());
        reserveTable.setStatus(ReservationStatus.CONFIRMED);
        reserveTable.setUpdatedAt(LocalDateTime.now());
        if (bestFit.getStatus() == TableStatus.AVAILABLE) bestFit.setStatus(TableStatus.RESERVED);
        restaurantTableRepository.save(bestFit);
        String assignedTableNumber = bestFit.getTableNumber();

        ReserveTable updated = reserveTableRepository.save(reserveTable);
        if (oldTable != null && !oldTable.equals(bestFit.getId())) releaseTableIfUnused(oldTable, id);
        sync.copyToCustomer(updated);
        reserveTableRepository.flush();

        String displayTime = newTime.format(INDIAN_TIME_FORMATTER);
        String session = (newTime.getHour() < 17) ? "LUNCH" : "DINNER";
        boolean highChairRequired = children > 0;

        String confirmationMsg = (updated.getStatus() == ReservationStatus.CONFIRMED)
                ? "Reservation updated and confirmed for " + newTotalGuests + " guests at " + displayTime + " (Table " + assignedTableNumber + ")."
                : "Reservation updated. Table allocation is pending host desk assignment.";

        ReserveTableResponse response = mapToResponse(updated);
        response.setDisplayTime(displayTime);
        response.setMealSession(session);
        response.setAdults(adults);
        response.setChildren(children);
        response.setHighChairStaged(highChairRequired);
        response.setTableNumber(assignedTableNumber);
        response.setConfirmationMessage(confirmationMsg);

        return response;
    }

    // ==========================================
    // 7. CONFIRM RESERVATION
    // ==========================================
    @Override
    public ReserveTableResponse confirmReserveTable(Long id) {

        ReserveTable reserveTable = reserveTableRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Reserve table not found with ID: " + id));

        if (reserveTable.getStatus() == ReservationStatus.CANCELLED
                || reserveTable.getStatus() == ReservationStatus.COMPLETED
                || reserveTable.getStatus() == ReservationStatus.CHECKED_IN) {
            throw new IllegalStateException("Reservation is not eligible for confirmation.");
        }
        return autoAllocateTable(id);
    }

    // ==========================================
    // 8. FEATURE #94: CANCEL RESERVATION
    // ==========================================
    @Override
    public ReserveTableResponse cancelReserveTable(Long id) {

        ReserveTable reserveTable = lockReservation(id);

        if (reserveTable.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Reservation is already cancelled");
        }
        if (reserveTable.getStatus() == ReservationStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel a completed dining reservation");
        }

        com.godavariskitchen.security.CustomerScope.requireOwner(reserveTable.getCustomerId());
        if (reserveTable.getStatus() == ReservationStatus.CHECKED_IN) throw new IllegalStateException("Complete a checked-in booking instead.");
        for (var food : dineInOrderRepository.findByReservationIdOrderByCreatedAtDesc(id)) {
            entityManager.refresh(food, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            if (food.getStatus() == com.godavariskitchen.enums.DineInOrderStatus.CANCELLED) continue;
            if (food.getStatus() != com.godavariskitchen.enums.DineInOrderStatus.PRE_ORDERED) {
                throw new IllegalStateException("Food preparation has started. Contact the restaurant.");
            }
            var payments = paymentRepository.findByOrderTypeAndReferenceOrderIdOrderByCreatedAtDesc(
                    com.godavariskitchen.enums.PaymentOrderType.DINE_IN_TABLE, food.getId());
            if (com.godavariskitchen.security.CustomerScope.isCustomer()
                    && (!payments.isEmpty() || food.getAdvancePaidAmount().signum() > 0)) {
                throw new IllegalStateException("Contact restaurant staff for cancellation and payment reconciliation.");
            }
            food.setStatus(com.godavariskitchen.enums.DineInOrderStatus.CANCELLED);
        }
        String freedTableNumber = reserveTable.getTableId() == null ? null
                : restaurantTableRepository.findById(reserveTable.getTableId()).map(RestaurantTable::getTableNumber).orElse(null);

        reserveTable.setStatus(ReservationStatus.CANCELLED);
        reserveTable.setUpdatedAt(LocalDateTime.now());

        ReserveTable updatedReserveTable = reserveTableRepository.save(reserveTable);
        if (reserveTable.getTableId() != null) releaseTableIfUnused(reserveTable.getTableId(), id);
        sync.copyToCustomer(updatedReserveTable);
        reserveTableRepository.flush();

        ReserveTableResponse response = mapToResponse(updatedReserveTable);
        String cancelMsg = (freedTableNumber != null)
                ? "Reservation #" + id + " has been cancelled successfully. Table " + freedTableNumber + " released back to inventory."
                : "Reservation #" + id + " has been cancelled successfully.";
        response.setConfirmationMessage(cancelMsg);

        return response;
    }

    // ==========================================
    // 9. DELETE RESERVATION
    // ==========================================
    @Override
    public void deleteReserveTable(Long id) {

        ReserveTable reserveTable = reserveTableRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Reserve table not found with ID: " + id));

        if (reserveTable.getCustomerReservationId() != null
                || !dineInOrderRepository.findByReservationIdOrderByCreatedAtDesc(id).isEmpty()) {
            throw new IllegalStateException("Cancel linked customer bookings instead of deleting them");
        }
        if (reserveTable.getStatus() == ReservationStatus.CHECKED_IN) {
            throw new IllegalStateException("Complete checked-in reservations instead of deleting them.");
        }
        if (reserveTable.getTableId() != null) {
            restaurantTableRepository.findById(reserveTable.getTableId()).ifPresent(table -> {
                boolean hasOtherBooking = reserveTableRepository.findByTableId(table.getId()).stream()
                        .anyMatch(r -> !java.util.Objects.equals(r.getId(), id)
                                && (r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.PENDING));
                table.setStatus(hasOtherBooking ? TableStatus.RESERVED : TableStatus.AVAILABLE);
                restaurantTableRepository.save(table);
            });
        }

        reserveTableRepository.delete(reserveTable);
        reserveTableRepository.flush();
    }

    // ==========================================
    // 10. FEATURE #88: RESERVATION CALENDAR
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public ReservationCalendarResponse getReservationCalendar(LocalDate startDate, LocalDate endDate) {

        LocalDate effectiveStart = (startDate != null) ? startDate : LocalDate.now();
        LocalDate effectiveEnd = (endDate != null) ? endDate : effectiveStart.plusDays(30);

        if (java.time.temporal.ChronoUnit.DAYS.between(effectiveStart, effectiveEnd) > 62) throw new IllegalArgumentException("Select at most 63 calendar days.");
        if (effectiveEnd.isBefore(effectiveStart)) {
            throw new IllegalArgumentException("endDate cannot be before startDate");
        }

        List<ReserveTable> reservationsInRange = reserveTableRepository
                .findByReservationDateBetweenOrderByReservationDateAscReservationTimeAsc(effectiveStart, effectiveEnd);

        Map<LocalDate, List<ReserveTable>> groupedByDate = reservationsInRange.stream()
                .collect(Collectors.groupingBy(ReserveTable::getReservationDate));

        long totalActiveTables = restaurantTableRepository.findByActiveTrue().size();

        List<ReservationCalendarDayDto> dayList = new ArrayList<>();
        long grandTotalReservations = 0;
        long grandTotalGuests = 0;

        LocalDate current = effectiveStart;
        while (!current.isAfter(effectiveEnd)) {

            List<ReserveTable> forThisDate = groupedByDate.getOrDefault(current, List.of());

            long totalReservations = forThisDate.size();
            long confirmedCount = forThisDate.stream().filter(r -> r.getStatus() == ReservationStatus.CONFIRMED).count();
            long pendingCount = forThisDate.stream().filter(r -> r.getStatus() == ReservationStatus.PENDING).count();
            long cancelledCount = forThisDate.stream().filter(r -> r.getStatus() == ReservationStatus.CANCELLED).count();

            int totalGuests = forThisDate.stream()
                    .filter(r -> r.getStatus() != ReservationStatus.CANCELLED)
                    .mapToInt(ReserveTable::getNumberOfGuests)
                    .sum();

            String availabilityStatus;
            if (current.isBefore(LocalDate.now())) availabilityStatus = "PAST_TIME";
            else {
                var slots = getAvailableTimeSlots(current, null, 1);
                long available = slots.stream().filter(slot -> slot.isAvailable()).count();
                availabilityStatus = available == 0 ? "FULLY_BOOKED" : available <= 4 ? "NEAR_CAPACITY" : "OPEN";
            }

            List<ReserveTableResponse> responseList = forThisDate.stream()
                    .filter(r -> {
                        try { com.godavariskitchen.security.CustomerScope.requireOwner(r.getCustomerId()); return true; }
                        catch (org.springframework.security.access.AccessDeniedException e) { return false; }
                    })
                    .map(this::mapToResponse)
                    .toList();

            dayList.add(ReservationCalendarDayDto.builder()
                    .date(current)
                    .totalReservations(totalReservations)
                    .confirmedCount(confirmedCount)
                    .pendingCount(pendingCount)
                    .cancelledCount(cancelledCount)
                    .totalGuests(totalGuests)
                    .availabilityStatus(availabilityStatus)
                    .reservations(responseList)
                    .build());

            grandTotalReservations += totalReservations;
            grandTotalGuests += totalGuests;

            current = current.plusDays(1);
        }

        return ReservationCalendarResponse.builder()
                .startDate(effectiveStart)
                .endDate(effectiveEnd)
                .totalDays(dayList.size())
                .grandTotalReservations(grandTotalReservations)
                .grandTotalGuests(grandTotalGuests)
                .days(dayList)
                .build();
    }

    // ==========================================
    // 11. FEATURE #89: TIME SLOTS
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public List<TimeSlotResponse> getAvailableTimeSlots(
            LocalDate date, TableType tableType, Integer guestCount) {

        LocalDate queryDate = date != null ? date : LocalDate.now();

        if (guestCount != null && guestCount <= 0) {
            throw new IllegalArgumentException("Number of guests must be greater than zero.");
        }
        int guests = guestCount != null ? guestCount : 2;

        // All/default checks all types, just like Capacity Check.
        // A selected type never silently falls back to STANDARD.
        List<TableType> requestedTypes = tableType == null
                ? List.of(TableType.values())
                : List.of(tableType);

        List<RestaurantTable> allActiveTables = restaurantTableRepository.findByActiveTrue();

        Map<Long, TableType> actualTableTypes = allActiveTables.stream()
                .collect(Collectors.toMap(RestaurantTable::getId, RestaurantTable::getTableType));

        List<RestaurantTable> serviceableTables = allActiveTables.stream()
                .filter(t -> t.getStatus() != TableStatus.OUT_OF_SERVICE)
                .toList();

        Map<TableType, List<RestaurantTable>> tablesByType = serviceableTables.stream()
                .collect(Collectors.groupingBy(RestaurantTable::getTableType));

        List<ReserveTable> existingBookings = new ArrayList<>(
                reserveTableRepository.findByReservationDateAndStatus(
                        queryDate, ReservationStatus.CONFIRMED));
        existingBookings.addAll(reserveTableRepository.findByReservationDateAndStatus(
                queryDate, ReservationStatus.PENDING));
        existingBookings.addAll(reserveTableRepository.findByReservationDateAndStatus(
                queryDate, ReservationStatus.CHECKED_IN));

        // Generate eight lunch and eight dinner slots, 30 minutes apart.
        List<LocalTime> definedSlots = new ArrayList<>();
        for (LocalTime slot = LocalTime.of(12, 0);
                !slot.isAfter(LocalTime.of(15, 30)); slot = slot.plusMinutes(30)) {
            definedSlots.add(slot);
        }
        for (LocalTime slot = LocalTime.of(19, 0);
                !slot.isAfter(LocalTime.of(22, 30)); slot = slot.plusMinutes(30)) {
            definedSlots.add(slot);
        }

        List<TimeSlotResponse> slotResponses = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (LocalTime slot : definedSlots) {
            LocalDateTime requestedDateTime = LocalDateTime.of(queryDate, slot);
            String displayTime = slot.format(INDIAN_TIME_FORMATTER);
            String mealSession = slot.getHour() < 17 ? "LUNCH" : "DINNER";

            // Past dates and already elapsed slots cannot be booked.
            if (requestedDateTime.isBefore(now)) {
                slotResponses.add(TimeSlotResponse.builder()
                        .slotTime(slot)
                        .displayTime(displayTime)
                        .mealSession(mealSession)
                        .available(false)
                        .remainingTables(0)
                        .statusReason("PAST_TIME")
                        .build());
                continue;
            }

            // Same 90-minute collision window as Capacity Check.
            List<ReserveTable> collidingReservations = existingBookings.stream()
                    .filter(r -> r.getReservationTime() != null)
                    .filter(r -> java.time.Duration.between(
                                    requestedDateTime,
                                    LocalDateTime.of(queryDate, r.getReservationTime()))
                            .abs().compareTo(java.time.Duration.ofMinutes(DINING_DURATION_MINUTES)) < 0)
                    .toList();

            int remaining = 0;

            for (TableType type : requestedTypes) {
                List<RestaurantTable> tablesForType = tablesByType.getOrDefault(type, List.of());

                List<ReserveTable> bookingsForType = collidingReservations.stream()
                        .filter(r -> {
                            TableType bookingType = r.getTableType();
                            if (r.getTableId() != null && actualTableTypes.containsKey(r.getTableId())) {
                                bookingType = actualTableTypes.get(r.getTableId());
                            }
                            return (bookingType != null ? bookingType : TableType.STANDARD) == type;
                        })
                        .toList();

                // Exclude the physical tables already assigned to active bookings.
                java.util.Set<Long> allocatedTableIds = bookingsForType.stream()
                        .map(ReserveTable::getTableId)
                        .filter(id -> id != null)
                        .collect(Collectors.toSet());

                List<RestaurantTable> freeTables = tablesForType.stream()
                        .filter(t -> !allocatedTableIds.contains(t.getId()))
                        .collect(Collectors.toCollection(ArrayList::new));

                // Reserve estimated capacity for pending/unassigned bookings.
                // Consider all table sizes before counting tables for this request.
                List<ReserveTable> unallocatedBookings = bookingsForType.stream()
                        .filter(r -> r.getTableId() == null)
                        .sorted(Comparator.comparingInt(ReserveTable::getNumberOfGuests).reversed())
                        .toList();

                for (ReserveTable booking : unallocatedBookings) {
                    RestaurantTable suitableTable = freeTables.stream()
                            .filter(t -> t.getCapacity() >= booking.getNumberOfGuests())
                            .min(Comparator.comparingInt(RestaurantTable::getCapacity))
                            .orElse(null);
                    if (suitableTable != null) {
                        freeTables.remove(suitableTable);
                    }
                }

                // Count only remaining individual tables large enough for the party.
                remaining += (int) freeTables.stream()
                        .filter(t -> t.getCapacity() >= guests)
                        .count();
            }

            boolean isAvailable = remaining > 0;
            slotResponses.add(TimeSlotResponse.builder()
                    .slotTime(slot)
                    .displayTime(displayTime)
                    .mealSession(mealSession)
                    .available(isAvailable)
                    .remainingTables(remaining)
                    .statusReason(isAvailable ? "AVAILABLE" : "FULLY_BOOKED")
                    .build());
        }

        return slotResponses;
    }

    // ==========================================
    // 12. FEATURE #90: GUEST COUNT VALIDATION
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public GuestCountValidationResponse validateGuestCount(GuestCountValidationRequest request) {

        int adults = (request.getAdults() != null) ? request.getAdults() : 0;
        int children = (request.getChildren() != null) ? request.getChildren() : 0;
        if (children < 0) {
            throw new IllegalArgumentException("Children count cannot be negative.");
        }
        int total = adults + children;

        if (adults < 1) {
            throw new IllegalArgumentException("At least 1 adult guest is required for a reservation");
        }

        boolean requiresBanquet = total > MAX_STANDARD_ONLINE_GUESTS;
        boolean highChair = children > 0;

        String policy;
        if (requiresBanquet) {
            policy = "Large party of " + total + " guests detected. Online self-booking is limited to " 
                    + MAX_STANDARD_ONLINE_GUESTS + " guests. Please contact Godavari's Kitchen banquet desk directly.";
        } else if (highChair) {
            policy = "Party size of " + total + " confirmed (" + adults + " adults, " + children + " children). High chairs will be staged.";
        } else {
            policy = "Party size of " + total + " adults confirmed within standard dining limits.";
        }

        return GuestCountValidationResponse.builder()
                .adults(adults)
                .children(children)
                .totalGuests(total)
                .valid(!requiresBanquet)
                .requiresBanquetInquiry(requiresBanquet)
                .highChairRecommended(highChair)
                .policyMessage(policy)
                .build();
    }

    // ==========================================
    // 13. FEATURE #95: RESERVATION REMINDERS
    // ==========================================
    @Override
    public ReservationReminderResponse sendReservationReminders(LocalDate targetDate, Integer lookaheadHours) {

        LocalDate executionDate = (targetDate != null) ? targetDate : LocalDate.now();
        int hoursAhead = (lookaheadHours != null && lookaheadHours > 0) ? lookaheadHours : 4;

        LocalTime nowTime = LocalTime.now();
        LocalTime windowEnd = nowTime.plusHours(hoursAhead);

        List<ReserveTable> upcomingBookings = reserveTableRepository.findUpcomingConfirmedReservations(
                executionDate,
                ReservationStatus.CONFIRMED,
                nowTime,
                windowEnd
        );

        if (upcomingBookings.isEmpty()) {
            upcomingBookings = reserveTableRepository.findByReservationDateAndStatus(
                    executionDate,
                    ReservationStatus.CONFIRMED
            );
        }

        List<ReservationReminderResponse.ReminderDetail> reminderDetails = new ArrayList<>();

        for (ReserveTable res : upcomingBookings) {
            String displayTime = (res.getReservationTime() != null)
                    ? res.getReservationTime().format(INDIAN_TIME_FORMATTER)
                    : "Scheduled Time";

            String tableNum = (res.getTableId() != null)
                    ? restaurantTableRepository.findById(res.getTableId()).map(RestaurantTable::getTableNumber).orElse("Reserved Table")
                    : "Assigned Table";

            boolean needsHighChair = res.getSpecialRequest() != null 
                    && res.getSpecialRequest().toLowerCase().contains("high chair");

            String notification = "Namaste! Reminder from Godavari's Kitchen: your table reservation for " 
                    + res.getNumberOfGuests() + " guests is confirmed for today at " + displayTime 
                    + " (" + tableNum + ")." + (needsHighChair ? " High chairs are staged for your party." : "");

            reminderDetails.add(ReservationReminderResponse.ReminderDetail.builder()
                    .reservationId(res.getId())
                    .customerId(res.getCustomerId())
                    .tableNumber(tableNum)
                    .reservationDate(res.getReservationDate().toString())
                    .reservationTime(displayTime)
                    .numberOfGuests(res.getNumberOfGuests())
                    .highChairStaged(needsHighChair)
                    .reminderMessage(notification)
                    .deliveryStatus("SENT")
                    .build());
        }

        String currentSession = (nowTime.getHour() < 16) ? "LUNCH" : "DINNER";

        return ReservationReminderResponse.builder()
                .totalRemindersProcessed(reminderDetails.size())
                .reminderDate(executionDate)
                .triggerSession(currentSession)
                .reminders(reminderDetails)
                .build();
    }

    // ==========================================
    // 14. FEATURE #97: QR RESERVATION (GENERATION)
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public ReservationQrResponse generateReservationQr(Long reservationId) {

        ReserveTable reservation = reserveTableRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with ID: " + reservationId));
        com.godavariskitchen.security.CustomerScope.requireOwner(reservation.getCustomerId());

        String rawToken = "GK-RES-" + reservation.getId() + "-" + reservation.getReservationDate();
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(rawToken.getBytes());

        String scanUrl = "http://localhost:8080/api/reserve-table/qr/scan?token=" + token;
        String qrImage = qrCodeGeneratorService.generateQrCodeBase64(scanUrl, 300, 300);

        String tableNum = (reservation.getTableId() != null)
                ? restaurantTableRepository.findById(reservation.getTableId()).map(RestaurantTable::getTableNumber).orElse("UNASSIGNED")
                : "UNASSIGNED";

        String displayTime = (reservation.getReservationTime() != null)
                ? reservation.getReservationTime().format(INDIAN_TIME_FORMATTER)
                : null;

        return ReservationQrResponse.builder()
                .reservationId(reservation.getId())
                .customerId(reservation.getCustomerId())
                .tableNumber(tableNum)
                .reservationDate(reservation.getReservationDate())
                .displayTime(displayTime)
                .numberOfGuests(reservation.getNumberOfGuests())
                .status(reservation.getStatus().name())
                .verificationToken(token)
                .qrCodeDataUri(qrImage)
                .scanVerificationUrl(scanUrl)
                .build();
    }

    // ==========================================
    // 15. FEATURE #97: QR RESERVATION (VERIFICATION / SCAN)
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public ReserveTableResponse verifyAndScanQr(String token) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Verification token cannot be empty");
        }

        String decoded;
        try {
            decoded = new String(Base64.getUrlDecoder().decode(token));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Malformed QR verification token");
        }

        String[] parts = decoded.split("-");
        if (parts.length < 3 || !"GK".equals(parts[0]) || !"RES".equals(parts[1])) {
            throw new IllegalArgumentException("Invalid QR verification token structure");
        }

        Long reservationId;
        try {
            reservationId = Long.parseLong(parts[2]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid reservation identifier encoded in QR token");
        }

        ReserveTable reservation = reserveTableRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found for scanned QR: " + reservationId));

        return mapToResponse(reservation);
    }

    // ==========================================
    // 16. FEATURE #98: RESERVATION CAPACITY CHECK
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public ReservationCapacityResponse checkReservationCapacity(
            LocalDate date, String time, TableType tableType, Integer guests) {

        LocalDate checkDate = date != null ? date : LocalDate.now();

        // Accept both 12-hour AM/PM and 24-hour input.
        LocalTime checkTime;
        if (time == null || time.trim().isEmpty()) {
            checkTime = LocalTime.of(19, 30);
        } else {
            String sanitized = time.trim().toUpperCase(Locale.ENGLISH);
            try {
                if (sanitized.endsWith("AM") || sanitized.endsWith("PM")) {
                    checkTime = LocalTime.parse(
                            sanitized, DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH));
                } else {
                    checkTime = LocalTime.parse(
                            sanitized, DateTimeFormatter.ofPattern("H:mm"));
                }
            } catch (java.time.format.DateTimeParseException e) {
                try {
                    checkTime = LocalTime.parse(sanitized);
                } catch (java.time.format.DateTimeParseException ex) {
                    throw new IllegalArgumentException(
                            "Invalid time format: '" + time
                                    + "'. Expected a time such as 07:30 PM.");
                }
            }
        }

        if (guests != null && guests <= 0) {
            throw new IllegalArgumentException("Number of guests must be greater than zero.");
        }
        int requiredGuests = guests != null ? guests : 2;

        // Count active, serviceable tables and use the actual allocated type
        // where a reservation has already been assigned a physical table.
        List<RestaurantTable> allActiveTables = restaurantTableRepository.findByActiveTrue();
        Map<Long, TableType> actualTableTypes = allActiveTables.stream()
                .collect(Collectors.toMap(RestaurantTable::getId, RestaurantTable::getTableType));

        List<RestaurantTable> serviceableTables = allActiveTables.stream()
                .filter(t -> t.getStatus() != TableStatus.OUT_OF_SERVICE)
                .toList();

        List<ReserveTable> activeBookings = new ArrayList<>(
                reserveTableRepository.findByReservationDateAndStatus(
                        checkDate, ReservationStatus.CONFIRMED));
        activeBookings.addAll(reserveTableRepository.findByReservationDateAndStatus(
                checkDate, ReservationStatus.PENDING));
        activeBookings.addAll(reserveTableRepository.findByReservationDateAndStatus(
                checkDate, ReservationStatus.CHECKED_IN));

        LocalDateTime requestedDateTime = LocalDateTime.of(checkDate, checkTime);
        List<ReserveTable> collidingReservations = activeBookings.stream()
                .filter(r -> r.getReservationTime() != null)
                .filter(r -> java.time.Duration.between(
                                requestedDateTime,
                                LocalDateTime.of(checkDate, r.getReservationTime()))
                        .abs().compareTo(java.time.Duration.ofMinutes(DINING_DURATION_MINUTES)) < 0)
                .toList();

        // A non-null type restricts BOTH the summary and the breakdown.
        List<TableType> requestedTypes = tableType == null
                ? List.of(TableType.values())
                : List.of(tableType);

        int totalTables = 0;
        int totalSeatCapacity = 0;
        int bookedTables = 0;
        int bookedGuests = 0;
        int availableTables = 0;
        int availableSeatCapacity = 0;

        List<ReservationCapacityResponse.TableTypeCapacitySummary> breakdown = new ArrayList<>();

        for (TableType type : requestedTypes) {
            List<RestaurantTable> tablesForType = serviceableTables.stream()
                    .filter(t -> t.getTableType() == type)
                    .toList();

            List<ReserveTable> bookingsForType = collidingReservations.stream()
                    .filter(r -> {
                        TableType bookingType = r.getTableType();
                        if (r.getTableId() != null && actualTableTypes.containsKey(r.getTableId())) {
                            bookingType = actualTableTypes.get(r.getTableId());
                        }
                        return (bookingType != null ? bookingType : TableType.STANDARD) == type;
                    })
                    .toList();

            // Count each allocated table once, even if several bookings overlap
            // the requested interval at different times.
            java.util.Set<Long> allocatedTableIds = bookingsForType.stream()
                    .map(ReserveTable::getTableId)
                    .filter(id -> id != null)
                    .collect(Collectors.toSet());

            List<RestaurantTable> freeTables = tablesForType.stream()
                    .filter(t -> !allocatedTableIds.contains(t.getId()))
                    .collect(Collectors.toCollection(ArrayList::new));

            // Estimate table demand from unassigned active bookings.
            // Best-fit allocation leaves larger tables free where possible.
            List<ReserveTable> unallocatedBookings = bookingsForType.stream()
                    .filter(r -> r.getTableId() == null)
                    .sorted(Comparator.comparingInt(ReserveTable::getNumberOfGuests).reversed())
                    .toList();

            for (ReserveTable booking : unallocatedBookings) {
                RestaurantTable suitableTable = freeTables.stream()
                        .filter(t -> t.getCapacity() >= booking.getNumberOfGuests())
                        .min(Comparator.comparingInt(RestaurantTable::getCapacity))
                        .orElse(null);

                if (suitableTable != null) {
                    freeTables.remove(suitableTable);
                }
            }

            int typeTotal = tablesForType.size();
            int typeAvailable = freeTables.size();
            int maxCapacity = tablesForType.stream()
                    .mapToInt(RestaurantTable::getCapacity)
                    .max().orElse(0);

            // Check the capacity of genuinely remaining individual tables.
            boolean canAccommodate = freeTables.stream()
                    .anyMatch(t -> t.getCapacity() >= requiredGuests);

            breakdown.add(ReservationCapacityResponse.TableTypeCapacitySummary.builder()
                    .tableType(type)
                    .totalTables(typeTotal)
                    .availableTables(typeAvailable)
                    .maxCapacityPerTable(maxCapacity)
                    .canAccommodate(canAccommodate)
                    .build());

            totalTables += typeTotal;
            totalSeatCapacity += tablesForType.stream()
                    .mapToInt(RestaurantTable::getCapacity).sum();
            bookedTables += typeTotal - typeAvailable;
            bookedGuests += bookingsForType.stream()
                    .mapToInt(ReserveTable::getNumberOfGuests).sum();
            availableTables += typeAvailable;
            availableSeatCapacity += freeTables.stream()
                    .mapToInt(RestaurantTable::getCapacity).sum();
        }

        double occupancyPercentage = totalTables > 0
                ? Math.round(((double) bookedTables / totalTables) * 10000.0) / 100.0
                : 0.0;

        boolean suitableTableAvailable = breakdown.stream()
                .anyMatch(ReservationCapacityResponse.TableTypeCapacitySummary::isCanAccommodate);

        String capacityStatus;
        if (totalTables == 0 || availableTables == 0) {
            capacityStatus = "FULLY_BOOKED";
        } else if (!suitableTableAvailable || occupancyPercentage >= 75.0) {
            capacityStatus = "LIMITED_AVAILABILITY";
        } else {
            capacityStatus = "AVAILABLE";
        }

        String mealSession = checkTime.getHour() < 17 ? "LUNCH" : "DINNER";

        return ReservationCapacityResponse.builder()
                .checkDate(checkDate)
                .checkTime(checkTime)
                .displayTime(checkTime.format(INDIAN_TIME_FORMATTER))
                .mealSession(mealSession)
                .totalTables(totalTables)
                .totalSeatCapacity(totalSeatCapacity)
                .bookedTables(bookedTables)
                .bookedGuests(bookedGuests)
                .availableTables(availableTables)
                .availableSeatCapacity(availableSeatCapacity)
                .occupancyPercentage(occupancyPercentage)
                .capacityStatus(capacityStatus)
                .breakdownByType(breakdown)
                .build();
    }

    // ==========================================
    // 17. FEATURE #99: CHECK-IN
    // ==========================================
    @Override
    public ReserveTableResponse checkInReservation(Long reservationId) {
        ReserveTable reservation = lockReservation(reservationId);

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Cannot check in a CANCELLED reservation");
        }
        if (reservation.getStatus() == ReservationStatus.COMPLETED) {
            throw new IllegalStateException("Reservation has already been marked as COMPLETED");
        }
        if (reservation.getStatus() == ReservationStatus.CHECKED_IN) {
            throw new IllegalStateException("Guest party is already CHECKED_IN for reservation #" + reservationId);
        }
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new IllegalStateException("Only confirmed reservations can be checked in.");
        }
        if (reservation.getTableId() == null) {
            throw new IllegalStateException("Cannot check in: No physical table is allocated to reservation #" + reservationId);
        }

        RestaurantTable table = restaurantTableRepository.findById(reservation.getTableId())
                .orElseThrow(() -> new ResourceNotFoundException("Allocated table not found with ID: " + reservation.getTableId()));

        com.godavariskitchen.security.CustomerScope.requireStaff();
        entityManager.refresh(table, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        LocalDateTime scheduled = LocalDateTime.of(reservation.getReservationDate(), reservation.getReservationTime());
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(scheduled.minusMinutes(30)) || now.isAfter(scheduled.plusMinutes(DINING_DURATION_MINUTES))) {
            throw new IllegalStateException("Check-in is available near your reservation time.");
        }
        if (table.getStatus() == TableStatus.OCCUPIED || table.getStatus() == TableStatus.OUT_OF_SERVICE) {
            throw new IllegalStateException("Table is currently not ready for check-in.");
        }
        table.setStatus(TableStatus.OCCUPIED);
        restaurantTableRepository.save(table);

        reservation.setStatus(ReservationStatus.CHECKED_IN);
        reservation.setUpdatedAt(LocalDateTime.now());
        ReserveTable updated = reserveTableRepository.save(reservation);
        sync.copyToCustomer(updated);
        reserveTableRepository.flush();

        String displayTime = (updated.getReservationTime() != null)
                ? updated.getReservationTime().format(INDIAN_TIME_FORMATTER)
                : null;

        ReserveTableResponse response = mapToResponse(updated);
        response.setDisplayTime(displayTime);
        response.setTableNumber(table.getTableNumber());
        response.setConfirmationMessage("Guest successfully checked in. Table " + table.getTableNumber() + " is now OCCUPIED.");

        return response;
    }

    // ==========================================
    // 18. FEATURE #100: DINING COMPLETION / CHECKOUT
    // ==========================================
    @Override
    public ReserveTableResponse completeReservation(Long reservationId) {
        ReserveTable reservation = lockReservation(reservationId);

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Cannot complete a CANCELLED reservation");
        }
        if (reservation.getStatus() == ReservationStatus.COMPLETED) {
            throw new IllegalStateException("Reservation #" + reservationId + " is already marked as COMPLETED");
        }
        if (reservation.getStatus() != ReservationStatus.CHECKED_IN) {
            throw new IllegalStateException("Cannot complete reservation #" + reservationId + ": Guest party has not checked in yet (Current status: " + reservation.getStatus() + ")");
        }

        if (dineInOrderRepository.findByReservationIdOrderByCreatedAtDesc(reservationId).stream()
                .anyMatch(o -> o.getStatus() != com.godavariskitchen.enums.DineInOrderStatus.CANCELLED
                    && o.getStatus() != com.godavariskitchen.enums.DineInOrderStatus.COMPLETED)) {
            throw new IllegalStateException("Settle and complete all dining food orders before checkout.");
        }

        String releasedTableNumber = null;
        if (reservation.getTableId() != null) {
            RestaurantTable table = restaurantTableRepository.findById(reservation.getTableId()).orElse(null);
            if (table != null) {
                releasedTableNumber = table.getTableNumber();
                boolean hasOtherBooking = reserveTableRepository.findByTableId(table.getId()).stream()
                        .anyMatch(r -> !java.util.Objects.equals(r.getId(), reservationId)
                                && (r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.PENDING));
                table.setStatus(hasOtherBooking ? TableStatus.RESERVED : TableStatus.AVAILABLE);
                restaurantTableRepository.save(table);
            }
        }

        reservation.setStatus(ReservationStatus.COMPLETED);
        reservation.setUpdatedAt(LocalDateTime.now());
        ReserveTable updated = reserveTableRepository.save(reservation);
        sync.copyToCustomer(updated);
        reserveTableRepository.flush();

        String displayTime = (updated.getReservationTime() != null)
                ? updated.getReservationTime().format(INDIAN_TIME_FORMATTER)
                : null;

        ReserveTableResponse response = mapToResponse(updated);
        response.setDisplayTime(displayTime);
        response.setTableNumber(releasedTableNumber);

        String message = (releasedTableNumber != null)
                ? "Dining session completed. Table " + releasedTableNumber + " has been released."
                : "Dining session completed for reservation #" + reservationId + ".";
        response.setConfirmationMessage(message);

        return response;
    }

    // ==========================================
    // 19. FEATURE #103: SPECIAL REQUESTS
    // ==========================================
    @Override
    public ReserveTableResponse updateSpecialRequest(Long reservationId, String specialRequest) {
        ReserveTable reservation = lockReservation(reservationId);
        com.godavariskitchen.security.CustomerScope.requireOwner(reservation.getCustomerId());

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Cannot update special requests on a CANCELLED reservation");
        }
        if (reservation.getStatus() == ReservationStatus.COMPLETED) {
            throw new IllegalStateException("Cannot update special requests on a COMPLETED reservation");
        }

        String sanitized = (specialRequest != null) ? specialRequest.trim() : "";
        if (sanitized.isEmpty()) {
            throw new IllegalArgumentException("Special request details cannot be empty");
        }
        if (sanitized.length() > 500) {
            throw new IllegalArgumentException("Special request cannot exceed 500 characters");
        }

        reservation.setSpecialRequest(sanitized);
        reservation.setUpdatedAt(LocalDateTime.now());
        ReserveTable updated = reserveTableRepository.save(reservation);
        sync.copyToCustomer(updated);
        reserveTableRepository.flush();

        String lower = sanitized.toLowerCase();
        boolean highChairNeeded = lower.contains("high chair") || lower.contains("baby") || lower.contains("child");
        boolean celebrationTagged = lower.contains("birthday") || lower.contains("anniversary") || lower.contains("cake");
        boolean dietaryTagged = lower.contains("jain") || lower.contains("allergy") || lower.contains("no onion") || lower.contains("vegan");

        StringBuilder noteSummary = new StringBuilder("Special request updated for reservation #" + reservationId + ".");
        if (highChairNeeded) {
            noteSummary.append(" High chair staging flagged.");
        }
        if (celebrationTagged) {
            noteSummary.append(" Hospitality celebration team notified.");
        }
        if (dietaryTagged) {
            noteSummary.append(" Kitchen dietary alert attached.");
        }

        ReserveTableResponse response = mapToResponse(updated);
        response.setHighChairStaged(highChairNeeded);
        response.setConfirmationMessage(noteSummary.toString());

        return response;
    }

    // ==========================================
    // MAPPER: ENTITY -> RESPONSE DTO
    // ==========================================
    private ReserveTableResponse mapToResponse(ReserveTable reserveTable) {

        String displayTime = (reserveTable.getReservationTime() != null)
                ? reserveTable.getReservationTime().format(INDIAN_TIME_FORMATTER)
                : null;

        String session = null;
        if (reserveTable.getReservationTime() != null) {
            session = (reserveTable.getReservationTime().getHour() < 17) ? "LUNCH" : "DINNER";
        }

        String tableNumber = null;
        if (reserveTable.getTableId() != null) {
            tableNumber = restaurantTableRepository.findById(reserveTable.getTableId())
                    .map(RestaurantTable::getTableNumber)
                    .orElse(null);
        }

        return ReserveTableResponse.builder()
                .id(reserveTable.getId())
                .customerReservationId(reserveTable.getCustomerReservationId())
                .customerId(reserveTable.getCustomerId())
                .tableId(reserveTable.getTableId())
                .tableNumber(tableNumber)
                .tableType(reserveTable.getTableType())
                .reservationDate(reserveTable.getReservationDate())
                .reservationTime(reserveTable.getReservationTime())
                .displayTime(displayTime)
                .mealSession(session)
                .numberOfGuests(reserveTable.getNumberOfGuests())
                .status(reserveTable.getStatus())
                .specialRequest(reserveTable.getSpecialRequest())
                .createdAt(reserveTable.getCreatedAt())
                .updatedAt(reserveTable.getUpdatedAt())
                .build();
    }
}