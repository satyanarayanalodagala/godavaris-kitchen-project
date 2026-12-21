package com.godavariskitchen.service;

import java.time.LocalDate;
import java.util.List;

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
import com.godavariskitchen.dto.response.DeliveryAssignmentResponse;
import com.godavariskitchen.dto.response.DeliveryEarningsSummaryResponse;
import com.godavariskitchen.dto.response.DeliveryPartnerLoginResponse;
import com.godavariskitchen.dto.response.DeliveryPartnerProfileResponse;
import com.godavariskitchen.dto.response.DeliveryRatingsSummaryResponse;
import com.godavariskitchen.dto.response.GoogleMapsNavigationResponse;

public interface DeliveryPartnerService {

    // Partner onboarding & #164 Login
    DeliveryPartnerProfileResponse registerDeliveryPartner(DeliveryPartnerRegisterRequest request);

    DeliveryPartnerLoginResponse loginDeliveryPartner(DeliveryPartnerLoginRequest request);

    // #165 Assigned Orders (dispatch + fetch assigned/active orders)
    DeliveryAssignmentResponse assignOrderToPartner(AssignDeliveryRequest request);

    List<DeliveryAssignmentResponse> getAssignedOrders(Long partnerId);

    DeliveryAssignmentResponse getAssignmentDetails(Long assignmentId);

    // #166 Accept Delivery
    DeliveryAssignmentResponse respondToAssignment(Long assignmentId, AcceptDeliveryRequest request);

    // #167 Google Maps Navigation
    GoogleMapsNavigationResponse getGoogleMapsNavigation(Long assignmentId);

    // #168 Live GPS
    DeliveryPartnerProfileResponse updateLiveGps(Long partnerId, LiveGpsUpdateRequest request);

    // #169 ETA
    DeliveryAssignmentResponse updateDeliveryEta(Long assignmentId, DeliveryEtaUpdateRequest request);

    // #170 Delivery Status
    DeliveryAssignmentResponse updateDeliveryStatus(Long assignmentId, DeliveryStatusUpdateRequest request);

    // #171 Delivery History
    List<DeliveryAssignmentResponse> getDeliveryHistory(Long partnerId, LocalDate fromDate, LocalDate toDate);

    // #172 Delivery Ratings
    DeliveryAssignmentResponse rateDelivery(Long assignmentId, DeliveryRatingRequest request);

    DeliveryRatingsSummaryResponse getPartnerRatingsSummary(Long partnerId);

    // #173 Earnings Summary
    DeliveryEarningsSummaryResponse getPartnerEarningsSummary(Long partnerId);

    // #174 Availability Toggle
    DeliveryPartnerProfileResponse toggleAvailability(Long partnerId, AvailabilityToggleRequest request);

    // #175 Delivery Notes
    DeliveryAssignmentResponse updateDeliveryNotes(Long assignmentId, DeliveryNoteUpdateRequest request);

    // #176 OTP Verification
    DeliveryAssignmentResponse verifyDeliveryOtp(Long assignmentId, DeliveryOtpVerifyRequest request);

    // #177 Complete Delivery
    DeliveryAssignmentResponse completeDelivery(Long assignmentId, CompleteDeliveryRequest request);

    // #178 Profile Management
    DeliveryPartnerProfileResponse getPartnerProfile(Long partnerId);

    DeliveryPartnerProfileResponse updatePartnerProfile(Long partnerId, DeliveryPartnerProfileUpdateRequest request);

    List<DeliveryPartnerProfileResponse> getAllAvailablePartners();
}