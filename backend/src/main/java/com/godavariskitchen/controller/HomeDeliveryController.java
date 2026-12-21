package com.godavariskitchen.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.AssignDriverRequest;
import com.godavariskitchen.dto.request.CancelDeliveryRequest;
import com.godavariskitchen.dto.request.DeliveryAddressRequest;
import com.godavariskitchen.dto.request.DeliveryConfirmationRequest;
import com.godavariskitchen.dto.request.DeliveryDispatchRequest;
import com.godavariskitchen.dto.request.DeliveryFeedbackRequest;
import com.godavariskitchen.dto.request.DeliveryInstructionsRequest;
import com.godavariskitchen.dto.request.DeliveryZoneRequest;
import com.godavariskitchen.dto.request.DriverLocationUpdateRequest;
import com.godavariskitchen.dto.request.ReorderDeliveryRequest;
import com.godavariskitchen.dto.request.ScheduleDeliveryRequest;
import com.godavariskitchen.dto.request.VerifyDeliveryOtpRequest;
import com.godavariskitchen.dto.response.ApiResponse;
import com.godavariskitchen.dto.response.DeliveredStatusResponse;
import com.godavariskitchen.dto.response.DeliveryAddressResponse;
import com.godavariskitchen.dto.response.DeliveryChargeResponse;
import com.godavariskitchen.dto.response.DeliveryConfirmationResponse;
import com.godavariskitchen.dto.response.DeliveryEtaResponse;
import com.godavariskitchen.dto.response.DeliveryFeedbackResponse;
import com.godavariskitchen.dto.response.DeliveryRadiusCheckResponse;
import com.godavariskitchen.dto.response.DeliveryTimelineEventResponse;
import com.godavariskitchen.dto.response.DeliveryZoneResponse;
import com.godavariskitchen.dto.response.HomeDeliveryResponse;
import com.godavariskitchen.enums.DeliveryStatus;
import com.godavariskitchen.service.HomeDeliveryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/deliveries")
@RequiredArgsConstructor
public class HomeDeliveryController {

    private final HomeDeliveryService homeDeliveryService;

    // ==========================================
    // FEATURE #116: DELIVERY ADDRESS
    // ==========================================
    @PostMapping("/addresses")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DeliveryAddressResponse>> saveDeliveryAddress(
            @Valid @RequestBody DeliveryAddressRequest request) {

        DeliveryAddressResponse response = homeDeliveryService.saveDeliveryAddress(request);
        return new ResponseEntity<>(
                ApiResponse.<DeliveryAddressResponse>builder()
                        .success(true)
                        .message("Delivery address saved successfully")
                        .data(response)
                        .build(),
                HttpStatus.CREATED
        );
    }

    @GetMapping("/addresses/customer/{customerId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<DeliveryAddressResponse>>> getCustomerAddresses(
            @PathVariable Long customerId) {

        List<DeliveryAddressResponse> addresses = homeDeliveryService.getCustomerAddresses(customerId);
        return ResponseEntity.ok(
                ApiResponse.<List<DeliveryAddressResponse>>builder()
                        .success(true)
                        .message("Customer delivery addresses retrieved successfully")
                        .data(addresses)
                        .build()
        );
    }

    @PutMapping("/addresses/{addressId}/default")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DeliveryAddressResponse>> setDefaultAddress(
            @PathVariable Long addressId) {

        DeliveryAddressResponse response = homeDeliveryService.setDefaultAddress(addressId);
        return ResponseEntity.ok(
                ApiResponse.<DeliveryAddressResponse>builder()
                        .success(true)
                        .message("Default delivery address updated successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #117: DELIVERY ZONES
    // ==========================================
    @PostMapping("/zones")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER')")
    public ResponseEntity<ApiResponse<DeliveryZoneResponse>> createDeliveryZone(
            @Valid @RequestBody DeliveryZoneRequest request) {

        DeliveryZoneResponse response = homeDeliveryService.createDeliveryZone(request);
        return new ResponseEntity<>(
                ApiResponse.<DeliveryZoneResponse>builder()
                        .success(true)
                        .message("Delivery zone created successfully")
                        .data(response)
                        .build(),
                HttpStatus.CREATED
        );
    }

    @GetMapping("/zones")
    public ResponseEntity<ApiResponse<List<DeliveryZoneResponse>>> getActiveDeliveryZones() {

        List<DeliveryZoneResponse> zones = homeDeliveryService.getActiveDeliveryZones();
        return ResponseEntity.ok(
                ApiResponse.<List<DeliveryZoneResponse>>builder()
                        .success(true)
                        .message("Active delivery zones retrieved successfully")
                        .data(zones)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #118: DELIVERY RADIUS
    // ==========================================
    @GetMapping("/check-radius")
    public ResponseEntity<ApiResponse<DeliveryRadiusCheckResponse>> checkDeliveryRadius(
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam(required = false) String pincode) {

        DeliveryRadiusCheckResponse response = homeDeliveryService.checkDeliveryRadius(latitude, longitude, pincode);
        return ResponseEntity.ok(
                ApiResponse.<DeliveryRadiusCheckResponse>builder()
                        .success(true)
                        .message("Delivery radius serviceability checked successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #119: DELIVERY CHARGES
    // ==========================================
    @GetMapping("/calculate-charges")
    public ResponseEntity<ApiResponse<DeliveryChargeResponse>> calculateDeliveryCharges(
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam(required = false) String pincode,
            @RequestParam BigDecimal orderSubtotal) {

        DeliveryChargeResponse response = homeDeliveryService.calculateDeliveryCharges(
                latitude, longitude, pincode, orderSubtotal);
        return ResponseEntity.ok(
                ApiResponse.<DeliveryChargeResponse>builder()
                        .success(true)
                        .message("Delivery charges calculated successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #120: SCHEDULE DELIVERY
    // ==========================================
    @PostMapping("/dispatch")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<HomeDeliveryResponse>> createAndScheduleDelivery(
            @Valid @RequestBody DeliveryDispatchRequest request) {

        HomeDeliveryResponse response = homeDeliveryService.createAndScheduleDelivery(request);
        return new ResponseEntity<>(
                ApiResponse.<HomeDeliveryResponse>builder()
                        .success(true)
                        .message("Home delivery dispatch created successfully")
                        .data(response)
                        .build(),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{id}/schedule")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<HomeDeliveryResponse>> rescheduleDelivery(
            @PathVariable Long id,
            @Valid @RequestBody ScheduleDeliveryRequest request) {

        HomeDeliveryResponse response = homeDeliveryService.rescheduleDelivery(id, request);
        return ResponseEntity.ok(
                ApiResponse.<HomeDeliveryResponse>builder()
                        .success(true)
                        .message("Delivery schedule updated successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #121: DELIVERY INSTRUCTIONS
    // ==========================================
    @PutMapping("/{id}/instructions")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<HomeDeliveryResponse>> updateDeliveryInstructions(
            @PathVariable Long id,
            @Valid @RequestBody DeliveryInstructionsRequest request) {

        HomeDeliveryResponse response = homeDeliveryService.updateDeliveryInstructions(id, request);
        return ResponseEntity.ok(
                ApiResponse.<HomeDeliveryResponse>builder()
                        .success(true)
                        .message("Delivery instructions updated successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #122: DRIVER ASSIGNMENT
    // ==========================================
    @PutMapping("/{id}/assign-driver")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<HomeDeliveryResponse>> assignDriver(
            @PathVariable Long id,
            @Valid @RequestBody AssignDriverRequest request) {

        HomeDeliveryResponse response = homeDeliveryService.assignDriver(id, request);
        return ResponseEntity.ok(
                ApiResponse.<HomeDeliveryResponse>builder()
                        .success(true)
                        .message("Delivery partner assigned successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #123: LIVE TRACKING
    // ==========================================
    @PutMapping("/{id}/location")
    @PreAuthorize("hasAnyRole('DELIVERY_PARTNER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<HomeDeliveryResponse>> updateDriverLocation(
            @PathVariable Long id,
            @Valid @RequestBody DriverLocationUpdateRequest request) {

        HomeDeliveryResponse response = homeDeliveryService.updateDriverLocation(id, request);
        return ResponseEntity.ok(
                ApiResponse.<HomeDeliveryResponse>builder()
                        .success(true)
                        .message("Live driver telemetry updated successfully")
                        .data(response)
                        .build()
        );
    }

    @GetMapping("/{id}/track")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DELIVERY_PARTNER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<HomeDeliveryResponse>> getLiveTracking(@PathVariable Long id) {

        HomeDeliveryResponse response = homeDeliveryService.getLiveTracking(id);
        return ResponseEntity.ok(
                ApiResponse.<HomeDeliveryResponse>builder()
                        .success(true)
                        .message("Live delivery tracking retrieved successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #124: ETA
    // ==========================================
    @GetMapping("/{id}/eta")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DELIVERY_PARTNER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DeliveryEtaResponse>> getDeliveryEta(@PathVariable Long id) {

        DeliveryEtaResponse response = homeDeliveryService.getDeliveryEta(id);
        return ResponseEntity.ok(
                ApiResponse.<DeliveryEtaResponse>builder()
                        .success(true)
                        .message("Dynamic delivery ETA calculated successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #125: DELIVERY TIMELINE
    // ==========================================
    @GetMapping("/{id}/timeline")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DELIVERY_PARTNER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<DeliveryTimelineEventResponse>>> getDeliveryTimeline(
            @PathVariable Long id) {

        List<DeliveryTimelineEventResponse> timeline = homeDeliveryService.getDeliveryTimeline(id);
        return ResponseEntity.ok(
                ApiResponse.<List<DeliveryTimelineEventResponse>>builder()
                        .success(true)
                        .message("Delivery timeline retrieved successfully")
                        .data(timeline)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #126: DELIVERY OTP
    // ==========================================
    @PostMapping("/{id}/verify-otp")
    @PreAuthorize("hasAnyRole('DELIVERY_PARTNER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<HomeDeliveryResponse>> verifyDeliveryOtp(
            @PathVariable Long id,
            @Valid @RequestBody VerifyDeliveryOtpRequest request) {

        HomeDeliveryResponse response = homeDeliveryService.verifyDeliveryOtp(id, request);
        return ResponseEntity.ok(
                ApiResponse.<HomeDeliveryResponse>builder()
                        .success(true)
                        .message("Delivery OTP verified and order marked as DELIVERED")
                        .data(response)
                        .build()
        );
    }

    @PostMapping("/{id}/regenerate-otp")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DELIVERY_PARTNER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<HomeDeliveryResponse>> regenerateDeliveryOtp(@PathVariable Long id) {

        HomeDeliveryResponse response = homeDeliveryService.regenerateDeliveryOtp(id);
        return ResponseEntity.ok(
                ApiResponse.<HomeDeliveryResponse>builder()
                        .success(true)
                        .message("Fresh 4-digit delivery OTP generated successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #127: DELIVERED STATUS
    // ==========================================
    @GetMapping("/{id}/delivered-status")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DELIVERY_PARTNER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DeliveredStatusResponse>> getDeliveredStatus(@PathVariable Long id) {

        DeliveredStatusResponse response = homeDeliveryService.getDeliveredStatus(id);
        return ResponseEntity.ok(
                ApiResponse.<DeliveredStatusResponse>builder()
                        .success(true)
                        .message("Delivered status summary retrieved successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #128: DELIVERY HISTORY
    // ==========================================
    @GetMapping("/history/customer/{customerId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<List<HomeDeliveryResponse>>> getCustomerDeliveryHistory(
            @PathVariable Long customerId,
            @RequestParam(required = false) DeliveryStatus status) {

        List<HomeDeliveryResponse> history = homeDeliveryService.getCustomerDeliveryHistory(customerId, status);
        return ResponseEntity.ok(
                ApiResponse.<List<HomeDeliveryResponse>>builder()
                        .success(true)
                        .message("Customer delivery history retrieved successfully")
                        .data(history)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #129: CANCEL ORDER
    // ==========================================
    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<HomeDeliveryResponse>> cancelDelivery(
            @PathVariable Long id,
            @Valid @RequestBody CancelDeliveryRequest request) {

        HomeDeliveryResponse response = homeDeliveryService.cancelDelivery(id, request);
        return ResponseEntity.ok(
                ApiResponse.<HomeDeliveryResponse>builder()
                        .success(true)
                        .message("Delivery order cancelled successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #130: RESCHEDULE DELIVERY
    // ==========================================
    @PutMapping("/{id}/reschedule")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<HomeDeliveryResponse>> rescheduleDeliverySlot(
            @PathVariable Long id,
            @Valid @RequestBody ScheduleDeliveryRequest request) {

        HomeDeliveryResponse response = homeDeliveryService.rescheduleDeliverySlot(id, request);
        return ResponseEntity.ok(
                ApiResponse.<HomeDeliveryResponse>builder()
                        .success(true)
                        .message("Delivery slot rescheduled successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #131: CUSTOMER FEEDBACK
    // ==========================================
    @PostMapping("/{id}/feedback")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DeliveryFeedbackResponse>> submitDeliveryFeedback(
            @PathVariable Long id,
            @Valid @RequestBody DeliveryFeedbackRequest request) {

        DeliveryFeedbackResponse response = homeDeliveryService.submitDeliveryFeedback(id, request);
        return new ResponseEntity<>(
                ApiResponse.<DeliveryFeedbackResponse>builder()
                        .success(true)
                        .message("Delivery feedback submitted successfully")
                        .data(response)
                        .build(),
                HttpStatus.CREATED
        );
    }

    @GetMapping("/{id}/feedback")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DELIVERY_PARTNER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DeliveryFeedbackResponse>> getDeliveryFeedback(@PathVariable Long id) {

        DeliveryFeedbackResponse response = homeDeliveryService.getDeliveryFeedback(id);
        return ResponseEntity.ok(
                ApiResponse.<DeliveryFeedbackResponse>builder()
                        .success(true)
                        .message("Delivery feedback retrieved successfully")
                        .data(response)
                        .build()
        );
    }

    // ==========================================
    // FEATURE #132: REORDER
    // ==========================================
    @PostMapping("/{id}/reorder")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<HomeDeliveryResponse>> reorderDelivery(
            @PathVariable Long id,
            @RequestBody(required = false) ReorderDeliveryRequest request) {

        HomeDeliveryResponse response = homeDeliveryService.reorderDelivery(id, request);
        return new ResponseEntity<>(
                ApiResponse.<HomeDeliveryResponse>builder()
                        .success(true)
                        .message("Repeat home delivery created successfully")
                        .data(response)
                        .build(),
                HttpStatus.CREATED
        );
    }

    // ==========================================
    // FEATURE #133: DELIVERY CONFIRMATION
    // ==========================================
    @PostMapping("/{id}/confirm-receipt")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DeliveryConfirmationResponse>> confirmDeliveryReceipt(
            @PathVariable Long id,
            @RequestBody(required = false) DeliveryConfirmationRequest request) {

        DeliveryConfirmationResponse response = homeDeliveryService.confirmDeliveryReceipt(id, request);
        return ResponseEntity.ok(
                ApiResponse.<DeliveryConfirmationResponse>builder()
                        .success(true)
                        .message("Delivery receipt confirmed and Proof of Delivery generated")
                        .data(response)
                        .build()
        );
    }

    @GetMapping("/{id}/confirmation")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DELIVERY_PARTNER', 'ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'STAFF')")
    public ResponseEntity<ApiResponse<DeliveryConfirmationResponse>> getDeliveryConfirmation(@PathVariable Long id) {

        DeliveryConfirmationResponse response = homeDeliveryService.getDeliveryConfirmation(id);
        return ResponseEntity.ok(
                ApiResponse.<DeliveryConfirmationResponse>builder()
                        .success(true)
                        .message("Delivery confirmation details retrieved successfully")
                        .data(response)
                        .build()
        );
    }
}