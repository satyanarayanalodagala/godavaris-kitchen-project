package com.godavariskitchen.controller;

import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.godavariskitchen.repository.DeliveryPartnerRepository;
import com.godavariskitchen.repository.DeliveryAssignmentRepository;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.entity.DeliveryPartner;
import com.godavariskitchen.enums.Role;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.AcceptDeliveryRequest;
import com.godavariskitchen.dto.request.AssignDeliveryRequest;
import com.godavariskitchen.dto.request.AvailabilityToggleRequest;
import com.godavariskitchen.dto.request.CompleteDeliveryRequest;
import com.godavariskitchen.dto.request.DeliveryEtaUpdateRequest;
import com.godavariskitchen.dto.request.DeliveryNoteUpdateRequest;
import com.godavariskitchen.dto.request.DeliveryOtpVerifyRequest;
import com.godavariskitchen.dto.request.DeliveryPartnerLoginRequest;
import com.godavariskitchen.dto.request.DeliveryPartnerProfileUpdateRequest;
import com.godavariskitchen.dto.request.DeliveryPartnerRegisterRequest;
import com.godavariskitchen.dto.request.DeliveryRatingRequest;
import com.godavariskitchen.dto.request.DeliveryStatusUpdateRequest;
import com.godavariskitchen.dto.request.LiveGpsUpdateRequest;
import com.godavariskitchen.dto.response.ApiResponse;
import com.godavariskitchen.dto.response.DeliveryAssignmentResponse;
import com.godavariskitchen.dto.response.DeliveryEarningsSummaryResponse;
import com.godavariskitchen.dto.response.DeliveryPartnerLoginResponse;
import com.godavariskitchen.dto.response.DeliveryPartnerProfileResponse;
import com.godavariskitchen.dto.response.DeliveryRatingsSummaryResponse;
import com.godavariskitchen.dto.response.GoogleMapsNavigationResponse;
import com.godavariskitchen.service.DeliveryPartnerService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/delivery")
@RequiredArgsConstructor
public class DeliveryPartnerController {

    private final DeliveryPartnerService deliveryService;
    private final DeliveryPartnerRepository partnerRepository;
    private final DeliveryAssignmentRepository assignmentRepository;

    private boolean isDeliveryCaller() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Authentication required");
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_DELIVERY_PARTNER".equals(a.getAuthority()));
    }

    private Long authenticatedPartnerId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth.getPrincipal() instanceof CustomUserDetails principal)) {
            throw new AccessDeniedException("Delivery account required");
        }
        DeliveryPartner partner;
        if (principal.getUser() != null) {
            var user = principal.getUser();
            if (user.getRole() != Role.DELIVERY_PARTNER
                    || !Boolean.TRUE.equals(user.getActive())) {
                throw new AccessDeniedException("Delivery account is inactive");
            }
            partner = partnerRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new AccessDeniedException("Delivery profile not linked"));
        } else if (principal.getDeliveryPartner() != null) {
            partner = partnerRepository.findById(principal.getDeliveryPartnerId())
                    .orElseThrow(() -> new AccessDeniedException("Delivery profile not found"));
            if (partner.getUserId() != null) {
                throw new AccessDeniedException("Sign in using your linked account");
            }
        } else {
            throw new AccessDeniedException("Delivery account required");
        }
        if (!Boolean.TRUE.equals(partner.getActive())) {
            throw new AccessDeniedException("Delivery account is inactive");
        }
        return partner.getId();
    }

    private void requirePartnerAccess(Long partnerId) {
        if (isDeliveryCaller() && !authenticatedPartnerId().equals(partnerId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private void requireAssignmentAccess(Long assignmentId) {
        if (!isDeliveryCaller()) {
            return;
        }
        Long partnerId = authenticatedPartnerId();
        boolean owned = assignmentRepository.findById(assignmentId)
                .map(a -> a.getDeliveryPartner() != null
                        && partnerId.equals(a.getDeliveryPartner().getId()))
                .orElse(false);
        if (!owned) {
            throw new AccessDeniedException("Access denied");
        }
    }

    @GetMapping("/partners/me")
    @PreAuthorize("hasRole('DELIVERY_PARTNER')")
    public ResponseEntity<ApiResponse<DeliveryPartnerProfileResponse>> getMyProfile() {
        return ResponseEntity.ok(okResponse("Delivery profile retrieved",
                deliveryService.getPartnerProfile(authenticatedPartnerId())));
    }

    private <T> ApiResponse<T> okResponse(String message, T data) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setSuccess(true);
        response.setMessage(message);
        response.setData(data);
        return response;
    }

    // ==========================================
    // PARTNER ONBOARDING & #164 LOGIN
    // ==========================================
    @PostMapping("/partners/register")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER')")
    public ResponseEntity<ApiResponse<DeliveryPartnerProfileResponse>> registerDeliveryPartner(
            @Valid @RequestBody DeliveryPartnerRegisterRequest request) {
        DeliveryPartnerProfileResponse data = deliveryService.registerDeliveryPartner(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(okResponse("Delivery partner registered successfully", data));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<DeliveryPartnerLoginResponse>> loginDeliveryPartner(
            @Valid @RequestBody DeliveryPartnerLoginRequest request) {
        DeliveryPartnerLoginResponse data = deliveryService.loginDeliveryPartner(request);
        return ResponseEntity.ok(okResponse("Delivery partner logged in successfully", data));
    }

    // ==========================================
    // #165 ASSIGNED ORDERS
    // ==========================================
    @PostMapping("/assignments")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER', 'CHEF', 'KITCHEN_STAFF', 'STAFF')")
    public ResponseEntity<ApiResponse<DeliveryAssignmentResponse>> assignOrderToPartner(
            @Valid @RequestBody AssignDeliveryRequest request) {
        DeliveryAssignmentResponse data = deliveryService.assignOrderToPartner(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(okResponse("Order assigned to delivery partner", data));
    }

    @GetMapping("/partners/{partnerId}/assigned-orders")
    public ResponseEntity<ApiResponse<List<DeliveryAssignmentResponse>>> getAssignedOrders(
            @PathVariable Long partnerId) {
        requirePartnerAccess(partnerId);
        List<DeliveryAssignmentResponse> data = deliveryService.getAssignedOrders(partnerId);
        return ResponseEntity.ok(okResponse("Active assigned orders retrieved", data));
    }

    @GetMapping("/assignments/{assignmentId}")
    public ResponseEntity<ApiResponse<DeliveryAssignmentResponse>> getAssignmentDetails(
            @PathVariable Long assignmentId) {
        requireAssignmentAccess(assignmentId);
        DeliveryAssignmentResponse data = deliveryService.getAssignmentDetails(assignmentId);
        return ResponseEntity.ok(okResponse("Delivery assignment details retrieved", data));
    }

    // ==========================================
    // #166 ACCEPT DELIVERY
    // ==========================================
    @PostMapping("/assignments/{assignmentId}/accept")
    public ResponseEntity<ApiResponse<DeliveryAssignmentResponse>> respondToAssignment(
            @PathVariable Long assignmentId,
            @RequestBody(required = false) AcceptDeliveryRequest request) {
        requireAssignmentAccess(assignmentId);
        DeliveryAssignmentResponse data = deliveryService.respondToAssignment(assignmentId, request);
        return ResponseEntity.ok(okResponse("Delivery assignment response recorded", data));
    }

    // ==========================================
    // #167 GOOGLE MAPS NAVIGATION
    // ==========================================
    @GetMapping("/assignments/{assignmentId}/navigation")
    public ResponseEntity<ApiResponse<GoogleMapsNavigationResponse>> getGoogleMapsNavigation(
            @PathVariable Long assignmentId) {
        requireAssignmentAccess(assignmentId);
        GoogleMapsNavigationResponse data = deliveryService.getGoogleMapsNavigation(assignmentId);
        return ResponseEntity.ok(okResponse("Google Maps navigation route generated", data));
    }

    // ==========================================
    // #168 LIVE GPS
    // ==========================================
    @PatchMapping("/partners/{partnerId}/gps")
    public ResponseEntity<ApiResponse<DeliveryPartnerProfileResponse>> updateLiveGps(
            @PathVariable Long partnerId,
            @Valid @RequestBody LiveGpsUpdateRequest request) {
        requirePartnerAccess(partnerId);
        DeliveryPartnerProfileResponse data = deliveryService.updateLiveGps(partnerId, request);
        return ResponseEntity.ok(okResponse("Live GPS coordinates updated", data));
    }

    // ==========================================
    // #169 ETA
    // ==========================================
    @PatchMapping("/assignments/{assignmentId}/eta")
    public ResponseEntity<ApiResponse<DeliveryAssignmentResponse>> updateDeliveryEta(
            @PathVariable Long assignmentId,
            @Valid @RequestBody DeliveryEtaUpdateRequest request) {
        requireAssignmentAccess(assignmentId);
        DeliveryAssignmentResponse data = deliveryService.updateDeliveryEta(assignmentId, request);
        return ResponseEntity.ok(okResponse("Delivery ETA updated", data));
    }

    // ==========================================
    // #170 DELIVERY STATUS
    // ==========================================
    @PatchMapping("/assignments/{assignmentId}/status")
    public ResponseEntity<ApiResponse<DeliveryAssignmentResponse>> updateDeliveryStatus(
            @PathVariable Long assignmentId,
            @Valid @RequestBody DeliveryStatusUpdateRequest request) {
        requireAssignmentAccess(assignmentId);
        DeliveryAssignmentResponse data = deliveryService.updateDeliveryStatus(assignmentId, request);
        return ResponseEntity.ok(okResponse("Delivery status updated to " + request.getStatus(), data));
    }

    // ==========================================
    // #171 DELIVERY HISTORY
    // ==========================================
    @GetMapping("/partners/{partnerId}/history")
    public ResponseEntity<ApiResponse<List<DeliveryAssignmentResponse>>> getDeliveryHistory(
            @PathVariable Long partnerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        requirePartnerAccess(partnerId);
        List<DeliveryAssignmentResponse> data = deliveryService.getDeliveryHistory(partnerId, fromDate, toDate);
        return ResponseEntity.ok(okResponse("Delivery history retrieved", data));
    }

    // ==========================================
    // #172 DELIVERY RATINGS
    // ==========================================
    @PostMapping("/assignments/{assignmentId}/rating")
    public ResponseEntity<ApiResponse<DeliveryAssignmentResponse>> rateDelivery(
            @PathVariable Long assignmentId,
            @Valid @RequestBody DeliveryRatingRequest request) {
        DeliveryAssignmentResponse data = deliveryService.rateDelivery(assignmentId, request);
        return ResponseEntity.ok(okResponse("Customer delivery rating submitted", data));
    }

    @GetMapping("/partners/{partnerId}/ratings")
    public ResponseEntity<ApiResponse<DeliveryRatingsSummaryResponse>> getPartnerRatingsSummary(
            @PathVariable Long partnerId) {
        requirePartnerAccess(partnerId);
        DeliveryRatingsSummaryResponse data = deliveryService.getPartnerRatingsSummary(partnerId);
        return ResponseEntity.ok(okResponse("Delivery partner ratings summary retrieved", data));
    }

    // ==========================================
    // #173 EARNINGS SUMMARY
    // ==========================================
    @GetMapping("/partners/{partnerId}/earnings")
    public ResponseEntity<ApiResponse<DeliveryEarningsSummaryResponse>> getPartnerEarningsSummary(
            @PathVariable Long partnerId) {
        requirePartnerAccess(partnerId);
        DeliveryEarningsSummaryResponse data = deliveryService.getPartnerEarningsSummary(partnerId);
        return ResponseEntity.ok(okResponse("Delivery partner earnings summary retrieved", data));
    }

    // ==========================================
    // #174 AVAILABILITY TOGGLE
    // ==========================================
    @PatchMapping("/partners/{partnerId}/availability")
    public ResponseEntity<ApiResponse<DeliveryPartnerProfileResponse>> toggleAvailability(
            @PathVariable Long partnerId,
            @Valid @RequestBody AvailabilityToggleRequest request) {
        requirePartnerAccess(partnerId);
        DeliveryPartnerProfileResponse data = deliveryService.toggleAvailability(partnerId, request);
        return ResponseEntity.ok(okResponse("Delivery partner availability updated", data));
    }

    // ==========================================
    // #175 DELIVERY NOTES
    // ==========================================
    @PatchMapping("/assignments/{assignmentId}/notes")
    public ResponseEntity<ApiResponse<DeliveryAssignmentResponse>> updateDeliveryNotes(
            @PathVariable Long assignmentId,
            @Valid @RequestBody DeliveryNoteUpdateRequest request) {
        requireAssignmentAccess(assignmentId);
        DeliveryAssignmentResponse data = deliveryService.updateDeliveryNotes(assignmentId, request);
        return ResponseEntity.ok(okResponse("Delivery notes updated", data));
    }

    // ==========================================
    // #176 OTP VERIFICATION
    // ==========================================
    @PostMapping("/assignments/{assignmentId}/verify-otp")
    public ResponseEntity<ApiResponse<DeliveryAssignmentResponse>> verifyDeliveryOtp(
            @PathVariable Long assignmentId,
            @Valid @RequestBody DeliveryOtpVerifyRequest request) {
        requireAssignmentAccess(assignmentId);
        DeliveryAssignmentResponse data = deliveryService.verifyDeliveryOtp(assignmentId, request);
        return ResponseEntity.ok(okResponse("Customer delivery OTP verified", data));
    }

    // ==========================================
    // #177 COMPLETE DELIVERY
    // ==========================================
    @PostMapping("/assignments/{assignmentId}/complete")
    public ResponseEntity<ApiResponse<DeliveryAssignmentResponse>> completeDelivery(
            @PathVariable Long assignmentId,
            @RequestBody(required = false) CompleteDeliveryRequest request) {
        requireAssignmentAccess(assignmentId);
        DeliveryAssignmentResponse data = deliveryService.completeDelivery(assignmentId, request);
        return ResponseEntity.ok(okResponse("Delivery completed successfully", data));
    }

    // ==========================================
    // #178 PROFILE MANAGEMENT
    // ==========================================
    @GetMapping("/partners/{partnerId}/profile")
    public ResponseEntity<ApiResponse<DeliveryPartnerProfileResponse>> getPartnerProfile(
            @PathVariable Long partnerId) {
        requirePartnerAccess(partnerId);
        DeliveryPartnerProfileResponse data = deliveryService.getPartnerProfile(partnerId);
        return ResponseEntity.ok(okResponse("Delivery partner profile retrieved", data));
    }

    @PutMapping("/partners/{partnerId}/profile")
    public ResponseEntity<ApiResponse<DeliveryPartnerProfileResponse>> updatePartnerProfile(
            @PathVariable Long partnerId,
            @Valid @RequestBody DeliveryPartnerProfileUpdateRequest request) {
        requirePartnerAccess(partnerId);
        DeliveryPartnerProfileResponse data = deliveryService.updatePartnerProfile(partnerId, request);
        return ResponseEntity.ok(okResponse("Delivery partner profile updated", data));
    }

    @GetMapping("/partners/available")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'RESTAURANT_MANAGER')")
    public ResponseEntity<ApiResponse<List<DeliveryPartnerProfileResponse>>> getAllAvailablePartners() {
        List<DeliveryPartnerProfileResponse> data = deliveryService.getAllAvailablePartners();
        return ResponseEntity.ok(okResponse("Available delivery partners retrieved", data));
    }
}