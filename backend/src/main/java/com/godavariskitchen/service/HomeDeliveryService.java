package com.godavariskitchen.service;

import java.math.BigDecimal;
import java.util.List;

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

public interface HomeDeliveryService {

    // #116 Delivery Address
    DeliveryAddressResponse saveDeliveryAddress(DeliveryAddressRequest request);

    List<DeliveryAddressResponse> getCustomerAddresses(Long customerId);

    DeliveryAddressResponse setDefaultAddress(Long addressId);

    // #117 Delivery Zones
    DeliveryZoneResponse createDeliveryZone(DeliveryZoneRequest request);

    List<DeliveryZoneResponse> getActiveDeliveryZones();

    // #118 Delivery Radius
    DeliveryRadiusCheckResponse checkDeliveryRadius(Double latitude, Double longitude, String pincode);

    // #119 Delivery Charges
    DeliveryChargeResponse calculateDeliveryCharges(Double latitude, Double longitude, String pincode, BigDecimal orderSubtotal);

    // #120 Schedule Delivery
    HomeDeliveryResponse createAndScheduleDelivery(DeliveryDispatchRequest request);

    HomeDeliveryResponse rescheduleDelivery(Long deliveryId, ScheduleDeliveryRequest request);

    // #121 Delivery Instructions
    HomeDeliveryResponse updateDeliveryInstructions(Long deliveryId, DeliveryInstructionsRequest request);

    // #122 Driver Assignment
    HomeDeliveryResponse assignDriver(Long deliveryId, AssignDriverRequest request);

    // #123 Live Tracking
    HomeDeliveryResponse updateDriverLocation(Long deliveryId, DriverLocationUpdateRequest request);

    HomeDeliveryResponse getLiveTracking(Long deliveryId);

    // #124 ETA
    DeliveryEtaResponse getDeliveryEta(Long deliveryId);

    // #125 Delivery Timeline
    List<DeliveryTimelineEventResponse> getDeliveryTimeline(Long deliveryId);

    // #126 Delivery OTP
    HomeDeliveryResponse verifyDeliveryOtp(Long deliveryId, VerifyDeliveryOtpRequest request);

    HomeDeliveryResponse regenerateDeliveryOtp(Long deliveryId);

    // #127 Delivered Status
    DeliveredStatusResponse getDeliveredStatus(Long deliveryId);

    // #128 Delivery History
    List<HomeDeliveryResponse> getCustomerDeliveryHistory(Long customerId, DeliveryStatus status);

    // #129 Cancel Order
    HomeDeliveryResponse cancelDelivery(Long deliveryId, CancelDeliveryRequest request);

    // #130 Reschedule Delivery (explicit post-booking slot rescheduling)
    HomeDeliveryResponse rescheduleDeliverySlot(Long deliveryId, ScheduleDeliveryRequest request);

    // #131 Customer Feedback
    DeliveryFeedbackResponse submitDeliveryFeedback(Long deliveryId, DeliveryFeedbackRequest request);

    DeliveryFeedbackResponse getDeliveryFeedback(Long deliveryId);

    // #132 Reorder
    HomeDeliveryResponse reorderDelivery(Long deliveryId, ReorderDeliveryRequest request);

    // #133 Delivery Confirmation
    DeliveryConfirmationResponse confirmDeliveryReceipt(Long deliveryId, DeliveryConfirmationRequest request);

    DeliveryConfirmationResponse getDeliveryConfirmation(Long deliveryId);
}