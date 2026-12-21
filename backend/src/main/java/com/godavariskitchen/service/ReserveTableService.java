package com.godavariskitchen.service;

import java.time.LocalDate;
import java.util.List;

import com.godavariskitchen.dto.request.GuestCountValidationRequest;
import com.godavariskitchen.dto.request.ReserveTableRequest;
import com.godavariskitchen.dto.response.GuestCountValidationResponse;
import com.godavariskitchen.dto.response.ReservationCalendarResponse;
import com.godavariskitchen.dto.response.ReservationCapacityResponse;
import com.godavariskitchen.dto.response.ReservationQrResponse;
import com.godavariskitchen.dto.response.ReservationReminderResponse;
import com.godavariskitchen.dto.response.ReserveTableResponse;
import com.godavariskitchen.dto.response.TimeSlotResponse;
import com.godavariskitchen.enums.TableType;

public interface ReserveTableService {

    // ==========================================
    // FEATURE #91: RESERVATION CREATION (12-Hour Indian Format)
    // ==========================================
    // Creates a table reservation, validates 12-hour operational slot windows,
    // verifies guest limits, and automatically allocates best-fit physical tables.
    ReserveTableResponse createReserveTable(ReserveTableRequest request);

    // Get a reservation by ID
    ReserveTableResponse getReserveTableById(Long id);

    // ==========================================
    // FEATURE #92: RESERVATION HISTORY
    // ==========================================
    // Get all reservations (sorted newest first)
    List<ReserveTableResponse> getAllReserveTables();

    // Get all reservations of a customer (chronologically sorted)
    List<ReserveTableResponse> getReserveTablesByCustomerId(Long customerId);

    // ==========================================
    // FEATURE #93: MODIFY RESERVATION
    // ==========================================
    // Update an existing reservation with table reallocation checks
    ReserveTableResponse updateReserveTable(Long id, ReserveTableRequest request);

    // ==========================================
    // FEATURE #94: CANCEL RESERVATION
    // ==========================================
    // Cancel a reservation and release the physical table back to AVAILABLE
    ReserveTableResponse cancelReserveTable(Long id);

    // Confirm a reservation
    ReserveTableResponse confirmReserveTable(Long id);

    // Delete a reservation
    void deleteReserveTable(Long id);

    // ==========================================
    // FEATURE #86: AUTO TABLE ALLOCATION
    // ==========================================
    // Auto-allocate best-fit table to an existing reservation
    ReserveTableResponse autoAllocateTable(Long reservationId);

    // ==========================================
    // FEATURE #88: RESERVATION CALENDAR
    // ==========================================
    // Aggregates bookings, guests, and operational capacity across a date range
    ReservationCalendarResponse getReservationCalendar(LocalDate startDate, LocalDate endDate);

    // ==========================================
    // FEATURE #89: TIME SLOTS (12-Hour Indian Format)
    // ==========================================
    // Fetches operating time slots with 12-hour display format and availability check
    List<TimeSlotResponse> getAvailableTimeSlots(LocalDate date, TableType tableType, Integer guestCount);

    // ==========================================
    // FEATURE #90: GUEST COUNT VALIDATION
    // ==========================================
    // Validates party size, computes breakdowns, and evaluates large-group banquet policies
    GuestCountValidationResponse validateGuestCount(GuestCountValidationRequest request);

    // ==========================================
    // FEATURE #95: RESERVATION REMINDER
    // ==========================================
    // Dispatches dining reminder notices for upcoming confirmed reservations within a target window
    ReservationReminderResponse sendReservationReminders(LocalDate targetDate, Integer lookaheadHours);

    // ==========================================
    // FEATURE #97: QR RESERVATION
    // ==========================================
    // Generates a Base64-encoded QR code containing secure reservation verification payload
    ReservationQrResponse generateReservationQr(Long reservationId);

    // Scans and validates verification token generated from QR payload
    ReserveTableResponse verifyAndScanQr(String token);

    // ==========================================
    // FEATURE #98: RESERVATION CAPACITY CHECK
    // ==========================================
    // Evaluates real-time occupancy, available tables, and seat thresholds for a target date/time
    ReservationCapacityResponse checkReservationCapacity(LocalDate date, String time, TableType tableType, Integer guests);

    // ==========================================
    // FEATURE #99: CHECK-IN
    // ==========================================
    // Marks reservation CHECKED_IN and updates the physical allocated table to OCCUPIED
    ReserveTableResponse checkInReservation(Long reservationId);

    // ==========================================
    // FEATURE #100: DINING COMPLETION / CHECKOUT
    // ==========================================
    // Marks a CHECKED_IN reservation as COMPLETED and releases the physical table back to AVAILABLE
    ReserveTableResponse completeReservation(Long reservationId);

    // ==========================================
    // FEATURE #103: SPECIAL REQUESTS
    // ==========================================
    // Updates dietary, celebration, high-chair, or seating preferences on an active reservation
    ReserveTableResponse updateSpecialRequest(Long reservationId, String specialRequest);
}