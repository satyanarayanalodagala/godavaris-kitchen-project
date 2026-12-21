package com.godavariskitchen.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.GuestCountValidationRequest;
import com.godavariskitchen.dto.request.ReserveTableRequest;
import com.godavariskitchen.dto.response.ApiResponse;
import com.godavariskitchen.dto.response.GuestCountValidationResponse;
import com.godavariskitchen.dto.response.ReservationCalendarResponse;
import com.godavariskitchen.dto.response.ReservationCapacityResponse;
import com.godavariskitchen.dto.response.ReservationQrResponse;
import com.godavariskitchen.dto.response.ReservationReminderResponse;
import com.godavariskitchen.dto.response.ReserveTableResponse;
import com.godavariskitchen.dto.response.TimeSlotResponse;
import com.godavariskitchen.enums.TableType;
import com.godavariskitchen.service.ReserveTableService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/reserve-table")
public class ReserveTableController {

    private final ReserveTableService reserveTableService;

    public ReserveTableController(
            ReserveTableService reserveTableService) {

        this.reserveTableService = reserveTableService;
    }

    // ==========================================
    // 1. FEATURE #91: CREATE TABLE RESERVATION
    // ==========================================

    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<ApiResponse<ReserveTableResponse>>
            createReserveTable(
                    @Valid @RequestBody ReserveTableRequest request) {

        ReserveTableResponse response =
                reserveTableService.createReserveTable(request);

        return new ResponseEntity<>(
                ApiResponse.<ReserveTableResponse>success(
                        "Table reservation request submitted successfully",
                        response
                ),
                HttpStatus.CREATED
        );
    }

    // ==========================================
    // 2. FEATURE #86: AUTO TABLE ALLOCATION
    // ==========================================

    @PostMapping("/{id}/auto-allocate")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<ReserveTableResponse>>
            autoAllocateTable(@PathVariable Long id) {

        ReserveTableResponse response =
                reserveTableService.autoAllocateTable(id);

        return ResponseEntity.ok(
                ApiResponse.<ReserveTableResponse>success(
                        "Optimal table auto-allocated successfully",
                        response
                )
        );
    }

    // ==========================================
    // 3. FEATURE #92: GET ALL RESERVATIONS
    // ==========================================

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<ReserveTableResponse>>>
            getAllReserveTables() {

        List<ReserveTableResponse> list =
                reserveTableService.getAllReserveTables();

        return ResponseEntity.ok(
                ApiResponse.<List<ReserveTableResponse>>success(
                        "All reservations retrieved successfully",
                        list
                )
        );
    }

    // ==========================================
    // 4. FEATURE #88: RESERVATION CALENDAR
    // ==========================================

    @GetMapping("/calendar")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF', 'CUSTOMER')")
    public ResponseEntity<ApiResponse<ReservationCalendarResponse>>
            getReservationCalendar(

                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate startDate,

                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate endDate) {

        ReservationCalendarResponse response =
                reserveTableService.getReservationCalendar(
                        startDate,
                        endDate
                );

        return ResponseEntity.ok(
                ApiResponse.<ReservationCalendarResponse>success(
                        "Reservation calendar retrieved successfully",
                        response
                )
        );
    }

    // ==========================================
    // 5. FEATURE #89: AVAILABLE TIME SLOTS
    // 12-HOUR FORMAT: 07:30 PM
    // ==========================================

    @GetMapping("/time-slots")
    public ResponseEntity<ApiResponse<List<TimeSlotResponse>>>
            getAvailableTimeSlots(

                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate date,

                    @RequestParam(required = false)
                    TableType tableType,

                    @RequestParam(required = false)
                    Integer guestCount) {

        List<TimeSlotResponse> slots =
                reserveTableService.getAvailableTimeSlots(
                        date,
                        tableType,
                        guestCount
                );

        return ResponseEntity.ok(
                ApiResponse.<List<TimeSlotResponse>>success(
                        "Available time slots retrieved successfully",
                        slots
                )
        );
    }

    // ==========================================
    // 6. FEATURE #90: GUEST COUNT VALIDATION
    // ==========================================

    @PostMapping("/validate-guests")
    public ResponseEntity<ApiResponse<GuestCountValidationResponse>>
            validateGuestCount(
                    @Valid @RequestBody GuestCountValidationRequest request) {

        GuestCountValidationResponse response =
                reserveTableService.validateGuestCount(request);

        return ResponseEntity.ok(
                ApiResponse.<GuestCountValidationResponse>success(
                        "Guest count validated successfully",
                        response
                )
        );
    }

    // ==========================================
    // 7. GET RESERVATION BY ID
    // ==========================================

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<ReserveTableResponse>>
            getReserveTableById(@PathVariable Long id) {

        ReserveTableResponse response =
                reserveTableService.getReserveTableById(id);

        return ResponseEntity.ok(
                ApiResponse.<ReserveTableResponse>success(
                        "Reservation details retrieved successfully",
                        response
                )
        );
    }

    // ==========================================
    // 8. FEATURE #92: CUSTOMER RESERVATION HISTORY
    // ==========================================

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<ReserveTableResponse>>>
            getReserveTablesByCustomerId(
                    @PathVariable Long customerId) {

        List<ReserveTableResponse> list =
                reserveTableService.getReserveTablesByCustomerId(
                        customerId
                );

        return ResponseEntity.ok(
                ApiResponse.<List<ReserveTableResponse>>success(
                        "Customer reservations retrieved successfully",
                        list
                )
        );
    }

    // ==========================================
    // 9. FEATURE #93: MODIFY RESERVATION
    // ==========================================

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER')")
    public ResponseEntity<ApiResponse<ReserveTableResponse>>
            updateReserveTable(

                    @PathVariable Long id,

                    @Valid
                    @RequestBody ReserveTableRequest request) {

        ReserveTableResponse response =
                reserveTableService.updateReserveTable(
                        id,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.<ReserveTableResponse>success(
                        "Reservation modified successfully",
                        response
                )
        );
    }

    // ==========================================
    // 10. CONFIRM RESERVATION
    // ==========================================

    @PutMapping("/{id}/confirm")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<ReserveTableResponse>>
            confirmReserveTable(@PathVariable Long id) {

        ReserveTableResponse response =
                reserveTableService.confirmReserveTable(id);

        return ResponseEntity.ok(
                ApiResponse.<ReserveTableResponse>success(
                        "Reservation confirmed and table assigned successfully",
                        response
                )
        );
    }

    // ==========================================
    // 11. FEATURE #94: CANCEL RESERVATION
    // ==========================================

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER')")
    public ResponseEntity<ApiResponse<ReserveTableResponse>>
            cancelReserveTable(@PathVariable Long id) {

        ReserveTableResponse response =
                reserveTableService.cancelReserveTable(id);

        return ResponseEntity.ok(
                ApiResponse.<ReserveTableResponse>success(
                        "Reservation cancelled successfully",
                        response
                )
        );
    }

    // ==========================================
    // 12. FEATURE #95: RESERVATION REMINDERS
    // ==========================================

    @PostMapping("/send-reminders")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<ReservationReminderResponse>>
            sendReservationReminders(

                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate date,

                    @RequestParam(required = false)
                    Integer lookaheadHours) {

        ReservationReminderResponse response =
                reserveTableService.sendReservationReminders(
                        date,
                        lookaheadHours
                );

        return ResponseEntity.ok(
                ApiResponse.<ReservationReminderResponse>success(
                        "Dining reservation reminder details prepared successfully",
                        response
                )
        );
    }

    // ==========================================
    // 13. FEATURE #97: GENERATE RESERVATION QR
    // ==========================================

    @GetMapping("/{id}/qr")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<ReservationQrResponse>>
            getReservationQr(@PathVariable Long id) {

        ReservationQrResponse response =
                reserveTableService.generateReservationQr(id);

        return ResponseEntity.ok(
                ApiResponse.<ReservationQrResponse>success(
                        "Reservation QR code generated successfully",
                        response
                )
        );
    }

    // ==========================================
    // 14. FEATURE #97: SCAN AND VERIFY QR CODE
    // ==========================================

    @GetMapping("/qr/scan")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<ReserveTableResponse>>
            scanReservationQr(@RequestParam String token) {

        ReserveTableResponse response =
                reserveTableService.verifyAndScanQr(token);

        return ResponseEntity.ok(
                ApiResponse.<ReserveTableResponse>success(
                        "QR Code scanned and verified successfully",
                        response
                )
        );
    }

    // ==========================================
    // 15. FEATURE #98: RESERVATION CAPACITY CHECK
    // ==========================================

    @GetMapping("/capacity-check")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<ReservationCapacityResponse>>
            checkCapacity(

                    @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate date,

                    @RequestParam(required = false)
                    String time,

                    @RequestParam(required = false)
                    TableType tableType,

                    @RequestParam(required = false)
                    Integer guests) {

        ReservationCapacityResponse response =
                reserveTableService.checkReservationCapacity(
                        date,
                        time,
                        tableType,
                        guests
                );

        return ResponseEntity.ok(
                ApiResponse.<ReservationCapacityResponse>success(
                        "Reservation capacity evaluation completed successfully",
                        response
                )
        );
    }

    // ==========================================
    // 16. DELETE RESERVATION - ADMIN ONLY
    // ==========================================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>>
            deleteReserveTable(@PathVariable Long id) {

        reserveTableService.deleteReserveTable(id);

        return ResponseEntity.ok(
                ApiResponse.<Void>success(
                        "Reservation deleted successfully",
                        null
                )
        );
    }

    // ==========================================
    // 17. FEATURE #99: RESTAURANT CHECK-IN
    // AUTHORIZED STAFF ONLY
    // ==========================================

    @PutMapping("/{id}/check-in")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<ReserveTableResponse>>
            checkInReservation(@PathVariable Long id) {

        ReserveTableResponse response =
                reserveTableService.checkInReservation(id);

        return ResponseEntity.ok(
                ApiResponse.<ReserveTableResponse>success(
                        "Guest checked in successfully",
                        response
                )
        );
    }

    // ==========================================
    // 18. FEATURE #100: DINING COMPLETION
    // CHECKOUT AFTER PAYMENT SETTLEMENT
    // ==========================================

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<ReserveTableResponse>>
            completeReservation(@PathVariable Long id) {

        ReserveTableResponse response =
                reserveTableService.completeReservation(id);

        return ResponseEntity.ok(
                ApiResponse.<ReserveTableResponse>success(
                        "Dining reservation completed successfully",
                        response
                )
        );
    }

    // ==========================================
    // 19. FEATURE #103: SPECIAL REQUESTS
    // ==========================================

    @PutMapping("/{id}/special-request")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<ReserveTableResponse>>
            updateSpecialRequest(

                    @PathVariable Long id,

                    @RequestBody Map<String, String> payload) {

        String specialRequest = payload != null
                ? payload.get("specialRequest")
                : null;

        ReserveTableResponse response =
                reserveTableService.updateSpecialRequest(
                        id,
                        specialRequest
                );

        return ResponseEntity.ok(
                ApiResponse.<ReserveTableResponse>success(
                        "Special request updated successfully",
                        response
                )
        );
    }
}