package com.godavariskitchen.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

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
import com.godavariskitchen.dto.response.DeliveryEarningsSummaryResponse.TripEarningBreakdown;
import com.godavariskitchen.dto.response.DeliveryPartnerLoginResponse;
import com.godavariskitchen.dto.response.DeliveryPartnerProfileResponse;
import com.godavariskitchen.dto.response.DeliveryRatingsSummaryResponse;
import com.godavariskitchen.dto.response.DeliveryRatingsSummaryResponse.DeliveryRatingItemResponse;
import com.godavariskitchen.dto.response.DeliveryTrackingLogResponse;
import com.godavariskitchen.dto.response.GoogleMapsNavigationResponse;
import com.godavariskitchen.entity.DeliveryAssignment;
import com.godavariskitchen.entity.DeliveryPartner;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.Role;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.entity.DeliveryTrackingLog;
import com.godavariskitchen.enums.DeliveryAssignmentStatus;
import com.godavariskitchen.enums.DeliveryPartnerDutyStatus;
import com.godavariskitchen.enums.DeliveryVehicleType;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.DeliveryAssignmentRepository;
import com.godavariskitchen.repository.DeliveryPartnerRepository;
import com.godavariskitchen.repository.DeliveryTrackingLogRepository;
import com.godavariskitchen.security.JwtService;
import com.godavariskitchen.service.DeliveryPartnerService;

import com.godavariskitchen.entity.Order;
import com.godavariskitchen.entity.AuditLog;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.util.CheckoutDeliveryGuard;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryPartnerServiceImpl implements DeliveryPartnerService {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter IST_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm:ss a");
    private static final DateTimeFormatter CODE_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final double KITCHEN_LAT = 16.9994;
    private static final double KITCHEN_LNG = 81.7712;

    private static final List<DeliveryAssignmentStatus> ACTIVE_ASSIGNMENT_STATUSES = List.of(
            DeliveryAssignmentStatus.ASSIGNED,
            DeliveryAssignmentStatus.ACCEPTED,
            DeliveryAssignmentStatus.PICKED_UP,
            DeliveryAssignmentStatus.IN_TRANSIT,
            DeliveryAssignmentStatus.NEAR_DESTINATION
    );

    private final DeliveryPartnerRepository partnerRepository;
    private final UserRepository userRepository;
    private final DeliveryAssignmentRepository assignmentRepository;
    private final DeliveryTrackingLogRepository trackingLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    @PersistenceContext private EntityManager em;

    // WhatsApp Cloud API configuration (reuses the existing project configuration)
    @Value("${whatsapp.api.enabled:false}")
    private boolean whatsappEnabled;

    @Value("${whatsapp.api.url:https://graph.facebook.com/v21.0}")
    private String whatsappApiUrl;

    @Value("${whatsapp.phone.number.id:}")
    private String whatsappPhoneNumberId;

    @Value("${whatsapp.access.token:}")
    private String whatsappAccessToken;

    private LocalDateTime nowIst() {
        return LocalDateTime.now(IST_ZONE);
    }

    private String formatIst(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(IST_FORMATTER) : null;
    }

    private DeliveryPartner findPartnerOrThrow(Long partnerId) {
        return partnerRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery partner not found with ID: " + partnerId));
    }

    private DeliveryAssignment findAssignmentOrThrow(Long assignmentId) {
        return assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery assignment not found with ID: " + assignmentId));
    }

    private void recordTrackingLog(DeliveryAssignment assignment, DeliveryAssignmentStatus status,
                                   String eventType, String description, Double lat, Double lng, String performedBy) {
        DeliveryTrackingLog trackingLog = DeliveryTrackingLog.builder()
                .deliveryAssignment(assignment)
                .status(status)
                .eventType(eventType)
                .description(description)
                .latitude(lat)
                .longitude(lng)
                .performedBy(performedBy)
                .eventTime(nowIst())
                .build();
        trackingLogRepository.save(trackingLog);
    }

    private String buildGoogleMapsNavUrl(double originLat, double originLng, double destLat, double destLng) {
        return String.format(
                "https://www.google.com/maps/dir/?api=1&origin=%.6f,%.6f&destination=%.6f,%.6f&travelmode=driving",
                originLat, originLng, destLat, destLng
        );
    }

    private double calculateHaversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double earthRadiusKm = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double km = earthRadiusKm * c;
        return Math.round(Math.max(0.5, km) * 100.0) / 100.0;
    }

    // =========================================================================
    // PARTNER REGISTRATION & #164 LOGIN
    // =========================================================================
    @Override
    @Transactional
    public DeliveryPartnerProfileResponse registerDeliveryPartner(DeliveryPartnerRegisterRequest request) {
        if (userRepository.findByEmailIgnoreCase(request.getEmail().trim()).isPresent()) {
            throw new IllegalArgumentException("An account already exists with this email");
        }
        if (partnerRepository.existsByEmailIgnoreCase(request.getEmail().trim())) {
            throw new IllegalArgumentException("A delivery partner with this email already exists");
        }
        if (partnerRepository.existsByPhone(request.getPhone().trim())) {
            throw new IllegalArgumentException("A delivery partner with this phone number already exists");
        }

        String partnerCode = "GK-DP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        DeliveryPartner partner = DeliveryPartner.builder()
                .partnerCode(partnerCode)
                .fullName(request.getFullName().trim())
                .phone(request.getPhone().trim())
                .email(request.getEmail().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .vehicleType(request.getVehicleType() != null ? request.getVehicleType() : DeliveryVehicleType.BIKE)
                .vehicleNumber(request.getVehicleNumber().trim().toUpperCase())
                .drivingLicenseNumber(request.getDrivingLicenseNumber())
                .assignedZone(request.getAssignedZone() != null && !request.getAssignedZone().isBlank()
                        ? request.getAssignedZone().trim()
                        : "Rajamahendravaram Central & Pushkar Ghat")
                .upiId(request.getUpiId())
                .bankAccountMasked(request.getBankAccountMasked())
                .emergencyContactPhone(request.getEmergencyContactPhone())
                .availableForOrders(true)
                .dutyStatus(DeliveryPartnerDutyStatus.ONLINE)
                .currentLatitude(KITCHEN_LAT)
                .currentLongitude(KITCHEN_LNG)
                .build();

        return mapToProfileResponse(partnerRepository.save(partner));
    }

    @Override
    @Transactional
    public DeliveryPartnerLoginResponse loginDeliveryPartner(DeliveryPartnerLoginRequest request) {
        String id = request.getIdentifier().trim();

        User staff = userRepository.findByEmailIgnoreCase(id)
                .or(() -> userRepository.findByMobileNumber(id)).orElse(null);
        DeliveryPartner partner;

        if (staff != null) {
            validateDeliveryUser(staff, request.getPassword());
            partner = partnerRepository.findByUserId(staff.getId()).orElse(null);
            if (partner == null) {
                // Existing admin accounts may not yet have an operational profile.
                // Never attach an unrelated existing profile automatically.
                if (partnerRepository.existsByEmailIgnoreCase(staff.getEmail())
                        || partnerRepository.existsByPhone(staff.getMobileNumber())) {
                    throw new IllegalArgumentException("Delivery profile requires administrator reconciliation");
                }
                partner = partnerRepository.save(DeliveryPartner.builder()
                        .userId(staff.getId())
                        .partnerCode("GK-DP-" + UUID.randomUUID().toString().substring(0, 16).toUpperCase())
                        .fullName((staff.getFirstName() + " " + staff.getLastName()).trim())
                        .email(staff.getEmail().trim().toLowerCase(java.util.Locale.ROOT))
                        .phone(staff.getMobileNumber())
                        .passwordHash(staff.getPassword())
                        .vehicleNumber("NOT PROVIDED")
                        .active(true)
                        .availableForOrders(false)
                        .dutyStatus(DeliveryPartnerDutyStatus.OFFLINE)
                        .build());
            }
        } else {
            partner = partnerRepository.findByEmailIgnoreCase(id)
                    .or(() -> partnerRepository.findByPhone(id))
                    .or(() -> partnerRepository.findByPartnerCodeIgnoreCase(id))
                    .orElseThrow(() -> new IllegalArgumentException("Invalid delivery partner credentials"));

            if (partner.getUserId() != null) {
                staff = userRepository.findById(partner.getUserId())
                        .orElseThrow(() -> new IllegalArgumentException("Invalid delivery partner credentials"));
                validateDeliveryUser(staff, request.getPassword());
            } else {
                // A standalone profile must not authenticate as an unrelated User.
                if (userRepository.findByEmailIgnoreCase(partner.getEmail()).isPresent()
                        || !passwordEncoder.matches(request.getPassword(), partner.getPasswordHash())) {
                    throw new IllegalArgumentException("Invalid delivery partner credentials");
                }
            }
        }

        if (!Boolean.TRUE.equals(partner.getActive())) {
            throw new IllegalArgumentException("Delivery partner account is deactivated. Contact branch manager.");
        }

        if (staff != null) {
            if (!staff.getEmail().equalsIgnoreCase(partner.getEmail())) {
                throw new IllegalArgumentException("Delivery profile requires administrator reconciliation");
            }
            // User is the authoritative password source for linked accounts.
            partner.setPasswordHash(staff.getPassword());
        }

        LocalDateTime now = nowIst();
        partner.setLastLoginAt(now);
        if (request.getCurrentLatitude() != null && request.getCurrentLongitude() != null) {
            partner.setCurrentLatitude(request.getCurrentLatitude());
            partner.setCurrentLongitude(request.getCurrentLongitude());
            partner.setLastLocationUpdatedAt(now);
        }
        partnerRepository.save(partner);

        String token = jwtService.generateToken(staff != null ? staff.getEmail() : partner.getEmail());
        int activeCount = assignmentRepository
                .findByDeliveryPartnerIdAndStatusInOrderByAssignedAtDesc(partner.getId(), ACTIVE_ASSIGNMENT_STATUSES)
                .size();

        return DeliveryPartnerLoginResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .role("DELIVERY_PARTNER")
                .partnerProfile(mapToProfileResponse(partner))
                .activeAssignedOrdersCount(activeCount)
                .build();
    }

    private void validateDeliveryUser(User user, String password) {
        if (user.getRole() != Role.DELIVERY_PARTNER
                || !Boolean.TRUE.equals(user.getActive())
                || !Boolean.TRUE.equals(user.getEmailVerified())
                || Boolean.TRUE.equals(user.getAccountLocked())
                || (user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now()))
                || !passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("Invalid delivery partner credentials");
        }
    }

    // =========================================================================
    // #165 ASSIGNED ORDERS
    // =========================================================================
    @Override
    @Transactional
    public DeliveryAssignmentResponse assignOrderToPartner(AssignDeliveryRequest request) {
        // The generic legacy endpoint cannot create new checkout deliveries.
        if (CheckoutDeliveryGuard.reserved(request.getKotNumber())) {
            throw CheckoutDeliveryGuard.conflict("Use Admin Orders to assign a verified checkout.");
        }
        DeliveryPartner partner = findPartnerOrThrow(request.getPartnerId());
        em.refresh(partner, LockModeType.PESSIMISTIC_WRITE);
        if (assignmentRepository.findByDeliveryPartnerIdAndStatusInOrderByAssignedAtDesc(
                partner.getId(), ACTIVE_ASSIGNMENT_STATUSES).stream()
                .anyMatch(a -> CheckoutDeliveryGuard.reserved(a.getKotNumber()))) {
            throw CheckoutDeliveryGuard.conflict("Partner already has an active checkout delivery.");
        }
        if (!Boolean.TRUE.equals(partner.getActive()) || !Boolean.TRUE.equals(partner.getAvailableForOrders())) {
            throw new IllegalArgumentException("Delivery partner " + partner.getFullName() + " is currently unavailable for orders");
        }

        double dropLat = request.getDropLatitude() != null ? request.getDropLatitude() : 17.0052;
        double dropLng = request.getDropLongitude() != null ? request.getDropLongitude() : 81.7824;
        double distanceKm = request.getEstimatedDistanceKm() != null
                ? request.getEstimatedDistanceKm()
                : calculateHaversineKm(KITCHEN_LAT, KITCHEN_LNG, dropLat, dropLng);
        int etaMinutes = request.getEstimatedArrivalMinutes() != null
                ? request.getEstimatedArrivalMinutes()
                : Math.max(12, (int) Math.round(distanceKm * 5 + 8));

        String deliveryCode = "DLV-GK-" + nowIst().format(CODE_DATE_FORMATTER) + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String otp = String.valueOf(ThreadLocalRandom.current().nextInt(1000, 10000));

        BigDecimal baseFee = request.getDeliveryFeeEarned() != null
                ? request.getDeliveryFeeEarned()
                : partner.getPerDeliveryBasePay();
        BigDecimal surge = request.getSurgeBonus() != null ? request.getSurgeBonus() : BigDecimal.ZERO;
        BigDecimal tip = request.getTipAmount() != null ? request.getTipAmount() : BigDecimal.ZERO;

        boolean isCod = Boolean.TRUE.equals(request.getCashOnDelivery());
        BigDecimal codAmount = isCod
                ? (request.getCodAmountToCollect() != null ? request.getCodAmountToCollect() : request.getOrderAmount())
                : BigDecimal.ZERO;

        LocalDateTime now = nowIst();
        DeliveryAssignment assignment = DeliveryAssignment.builder()
                .deliveryCode(deliveryCode)
                .deliveryPartner(partner)
                .referenceOrderId(request.getReferenceOrderId())
                .kotNumber(request.getKotNumber())
                .customerName(request.getCustomerName().trim())
                .customerPhone(request.getCustomerPhone().trim())
                .orderItemsSummary(request.getOrderItemsSummary().trim())
                .orderAmount(request.getOrderAmount())
                .cashOnDelivery(isCod)
                .codAmountToCollect(codAmount)
                .pickupAddress("Godavari's Kitchen, Pushkar Ghat, Rajamahendravaram - 533101")
                .pickupLatitude(KITCHEN_LAT)
                .pickupLongitude(KITCHEN_LNG)
                .dropAddress(request.getDropAddress().trim())
                .dropLandmark(request.getDropLandmark())
                .dropLatitude(dropLat)
                .dropLongitude(dropLng)
                .liveLatitude(partner.getCurrentLatitude())
                .liveLongitude(partner.getCurrentLongitude())
                .lastGpsPingAt(now)
                .googleMapsNavigationUrl(buildGoogleMapsNavUrl(KITCHEN_LAT, KITCHEN_LNG, dropLat, dropLng))
                .estimatedDistanceKm(distanceKm)
                .estimatedArrivalMinutes(etaMinutes)
                .estimatedDeliveryAt(now.plusMinutes(etaMinutes))
                .status(DeliveryAssignmentStatus.ASSIGNED)
                .deliveryNotes(request.getDeliveryNotes())
                .deliveryOtp(otp)
                .otpVerified(false)
                .deliveryFeeEarned(baseFee)
                .surgeBonus(surge)
                .tipAmount(tip)
                .assignedAt(now)
                .build();

        DeliveryAssignment saved = assignmentRepository.save(assignment);
        recordTrackingLog(saved, DeliveryAssignmentStatus.ASSIGNED, "DELIVERY_ASSIGNED",
                "Order #" + request.getReferenceOrderId() + " assigned to " + partner.getFullName()
                        + " (" + partner.getPartnerCode() + ") — Distance: " + distanceKm + " km, ETA: " + etaMinutes + " mins",
                partner.getCurrentLatitude(), partner.getCurrentLongitude(), "DISPATCH_SYSTEM");

        return mapToAssignmentResponse(saved, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryAssignmentResponse> getAssignedOrders(Long partnerId) {
        findPartnerOrThrow(partnerId);
        return assignmentRepository
                .findByDeliveryPartnerIdAndStatusInOrderByAssignedAtDesc(partnerId, ACTIVE_ASSIGNMENT_STATUSES)
                .stream()
                .map(a -> mapToAssignmentResponse(a, false))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryAssignmentResponse getAssignmentDetails(Long assignmentId) {
        return mapToAssignmentResponse(findAssignmentOrThrow(assignmentId), true);
    }

    // =========================================================================
    // #166 ACCEPT DELIVERY
    // =========================================================================
    @Override
    @Transactional
    public DeliveryAssignmentResponse respondToAssignment(Long assignmentId, AcceptDeliveryRequest request) {
        DeliveryAssignment assignment = findAssignmentOrThrow(assignmentId);
        CheckoutDeliveryGuard.lockForRider(em, assignment);
        if (assignment.getStatus() != DeliveryAssignmentStatus.ASSIGNED) {
            throw new IllegalArgumentException("Only ASSIGNED deliveries can be accepted or rejected. Current status: " + assignment.getStatus());
        }

        DeliveryPartner partner = assignment.getDeliveryPartner();
        LocalDateTime now = nowIst();
        boolean accept = request == null || request.getAccept() == null || Boolean.TRUE.equals(request.getAccept());

        if (request != null && request.getCurrentLatitude() != null && request.getCurrentLongitude() != null) {
            assignment.setLiveLatitude(request.getCurrentLatitude());
            assignment.setLiveLongitude(request.getCurrentLongitude());
            assignment.setLastGpsPingAt(now);
            partner.setCurrentLatitude(request.getCurrentLatitude());
            partner.setCurrentLongitude(request.getCurrentLongitude());
            partner.setLastLocationUpdatedAt(now);
        }

        if (accept) {
            assignment.setStatus(DeliveryAssignmentStatus.ACCEPTED);
            assignment.setAcceptedAt(now);
            if (request != null && request.getRevisedEtaMinutes() != null && request.getRevisedEtaMinutes() > 0) {
                assignment.setEstimatedArrivalMinutes(request.getRevisedEtaMinutes());
                assignment.setEstimatedDeliveryAt(now.plusMinutes(request.getRevisedEtaMinutes()));
            }
            partner.setDutyStatus(DeliveryPartnerDutyStatus.BUSY_ON_DELIVERY);
            partnerRepository.save(partner);
            assignmentRepository.save(assignment);

            recordTrackingLog(assignment, DeliveryAssignmentStatus.ACCEPTED, "DELIVERY_ACCEPTED",
                    "Delivery accepted by " + partner.getFullName() + " — Heading to Pushkar Ghat pickup counter",
                    assignment.getLiveLatitude(), assignment.getLiveLongitude(), partner.getFullName());
        } else {
            String reason = (request != null && request.getRejectionReason() != null && !request.getRejectionReason().isBlank())
                    ? request.getRejectionReason().trim()
                    : "Partner declined assignment";
            assignment.setStatus(DeliveryAssignmentStatus.REJECTED);
            assignment.setRejectionReason(reason);
            assignmentRepository.save(assignment);

            recordTrackingLog(assignment, DeliveryAssignmentStatus.REJECTED, "DELIVERY_REJECTED",
                    "Delivery rejected by " + partner.getFullName() + " — Reason: " + reason,
                    assignment.getLiveLatitude(), assignment.getLiveLongitude(), partner.getFullName());
        }

        return mapToAssignmentResponse(assignment, true);
    }

    // =========================================================================
    // #167 GOOGLE MAPS NAVIGATION
    // =========================================================================
    @Override
    @Transactional(readOnly = true)
    public GoogleMapsNavigationResponse getGoogleMapsNavigation(Long assignmentId) {
        DeliveryAssignment assignment = findAssignmentOrThrow(assignmentId);
        DeliveryPartner partner = assignment.getDeliveryPartner();

        double originLat = assignment.getLiveLatitude() != null ? assignment.getLiveLatitude()
                : (partner.getCurrentLatitude() != null ? partner.getCurrentLatitude() : KITCHEN_LAT);
        double originLng = assignment.getLiveLongitude() != null ? assignment.getLiveLongitude()
                : (partner.getCurrentLongitude() != null ? partner.getCurrentLongitude() : KITCHEN_LNG);

        boolean headingToPickup = assignment.getStatus() == DeliveryAssignmentStatus.ASSIGNED
                || assignment.getStatus() == DeliveryAssignmentStatus.ACCEPTED;

        double destLat = headingToPickup ? assignment.getPickupLatitude() : assignment.getDropLatitude();
        double destLng = headingToPickup ? assignment.getPickupLongitude() : assignment.getDropLongitude();
        String destLabel = headingToPickup ? "Godavari's Kitchen (Pickup)" : assignment.getCustomerName() + " (Customer Drop)";
        String destAddress = headingToPickup ? assignment.getPickupAddress() : assignment.getDropAddress();
        String destLandmark = headingToPickup ? "Pushkar Ghat Main Arch, Rajamahendravaram" : assignment.getDropLandmark();

        double distanceKm = calculateHaversineKm(originLat, originLng, destLat, destLng);
        int etaMins = Math.max(4, (int) Math.round(distanceKm * 4.5 + 3));

        String navUrl = buildGoogleMapsNavUrl(originLat, originLng, destLat, destLng);
        String previewUrl = String.format(
                "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f", destLat, destLng);

        return GoogleMapsNavigationResponse.builder()
                .assignmentId(assignment.getId())
                .deliveryCode(assignment.getDeliveryCode())
                .navigationStage(headingToPickup ? "TO_RESTAURANT_PICKUP" : "TO_CUSTOMER_DROP")
                .originLabel("Partner Live Location (" + partner.getFullName() + ")")
                .originLatitude(originLat)
                .originLongitude(originLng)
                .destinationLabel(destLabel)
                .destinationAddress(destAddress)
                .destinationLandmark(destLandmark)
                .destinationLatitude(destLat)
                .destinationLongitude(destLng)
                .estimatedDistanceKm(distanceKm)
                .estimatedArrivalMinutes(etaMins)
                .turnByTurnNavigationUrl(navUrl)
                .routePreviewUrl(previewUrl)
                .build();
    }

    // =========================================================================
    // #168 LIVE GPS
    // =========================================================================
    @Override
    @Transactional
    public DeliveryPartnerProfileResponse updateLiveGps(Long partnerId, LiveGpsUpdateRequest request) {
        DeliveryPartner partner = findPartnerOrThrow(partnerId);
        LocalDateTime now = nowIst();

        partner.setCurrentLatitude(request.getLatitude());
        partner.setCurrentLongitude(request.getLongitude());
        partner.setLastLocationUpdatedAt(now);
        partnerRepository.save(partner);

        List<DeliveryAssignment> activeList = assignmentRepository
                .findByDeliveryPartnerIdAndStatusInOrderByAssignedAtDesc(partnerId, ACTIVE_ASSIGNMENT_STATUSES);

        for (DeliveryAssignment active : activeList) {
            if (request.getActiveAssignmentId() == null || active.getId().equals(request.getActiveAssignmentId())) {
                active.setLiveLatitude(request.getLatitude());
                active.setLiveLongitude(request.getLongitude());
                active.setLastGpsPingAt(now);
                double remKm = calculateHaversineKm(
                        request.getLatitude(), request.getLongitude(),
                        active.getDropLatitude(), active.getDropLongitude());
                active.setEstimatedDistanceKm(remKm);
                active.setGoogleMapsNavigationUrl(buildGoogleMapsNavUrl(
                        request.getLatitude(), request.getLongitude(),
                        active.getDropLatitude(), active.getDropLongitude()));
                assignmentRepository.save(active);

                String landmarkInfo = (request.getLocationLandmark() != null && !request.getLocationLandmark().isBlank())
                        ? " near " + request.getLocationLandmark().trim() : "";
                String speedInfo = request.getSpeedKmph() != null ? " @ " + request.getSpeedKmph() + " km/h" : "";
                recordTrackingLog(active, active.getStatus(), "GPS_PING",
                        "Live GPS updated" + landmarkInfo + speedInfo + " (" + remKm + " km remaining)",
                        request.getLatitude(), request.getLongitude(), partner.getFullName());
            }
        }

        return mapToProfileResponse(partner);
    }

    // =========================================================================
    // #169 ETA
    // =========================================================================
    @Override
    @Transactional
    public DeliveryAssignmentResponse updateDeliveryEta(Long assignmentId, DeliveryEtaUpdateRequest request) {
        DeliveryAssignment assignment = findAssignmentOrThrow(assignmentId);
        if (assignment.getStatus() == DeliveryAssignmentStatus.DELIVERED
                || assignment.getStatus() == DeliveryAssignmentStatus.CANCELLED) {
            throw new IllegalArgumentException("Cannot update ETA for a closed delivery");
        }

        LocalDateTime now = nowIst();
        assignment.setEstimatedArrivalMinutes(request.getEstimatedArrivalMinutes());
        assignment.setEstimatedDeliveryAt(now.plusMinutes(request.getEstimatedArrivalMinutes()));
        if (request.getRemainingDistanceKm() != null) {
            assignment.setEstimatedDistanceKm(request.getRemainingDistanceKm());
        }
        assignmentRepository.save(assignment);

        String reason = (request.getTrafficReason() != null && !request.getTrafficReason().isBlank())
                ? " (" + request.getTrafficReason().trim() + ")" : "";
        recordTrackingLog(assignment, assignment.getStatus(), "ETA_UPDATED",
                "Delivery ETA updated to " + formatIst(assignment.getEstimatedDeliveryAt())
                        + " (+" + request.getEstimatedArrivalMinutes() + " mins)" + reason,
                assignment.getLiveLatitude(), assignment.getLiveLongitude(),
                assignment.getDeliveryPartner().getFullName());

        return mapToAssignmentResponse(assignment, true);
    }

    // =========================================================================
    // #256 OUT FOR DELIVERY WHATSAPP NOTIFICATION
    // =========================================================================
    private void sendOutForDeliveryWhatsAppNotification(DeliveryAssignment assignment) {
        if (!whatsappEnabled) {
            log.info("WhatsApp disabled. Out for Delivery notification skipped for assignment: {}",
                    assignment.getId());
            return;
        }

        if (whatsappPhoneNumberId == null || whatsappPhoneNumberId.isBlank()
                || whatsappAccessToken == null || whatsappAccessToken.isBlank()) {
            log.warn("WhatsApp configuration incomplete. Out for Delivery notification skipped for assignment: {}",
                    assignment.getId());
            return;
        }

        if (assignment.getCustomerPhone() == null || assignment.getCustomerPhone().isBlank()) {
            log.warn("Customer phone missing for Out for Delivery notification, assignment: {}",
                    assignment.getId());
            return;
        }

        String sanitizedPhone = assignment.getCustomerPhone().replaceAll("[^0-9]", "");
        if (sanitizedPhone.isBlank()) {
            log.warn("Invalid customer phone number for Out for Delivery notification, assignment: {}",
                    assignment.getId());
            return;
        }

        try {
            String eta = formatIst(assignment.getEstimatedDeliveryAt());
            String message = "Hello " + assignment.getCustomerName() + "!\n\n"
                    + "Your order #" + assignment.getReferenceOrderId()
                    + " is now OUT FOR DELIVERY.\n\n"
                    + "Delivery Partner: " + assignment.getDeliveryPartner().getFullName() + "\n"
                    + "Partner Phone: " + assignment.getDeliveryPartner().getPhone() + "\n"
                    + (eta != null ? "Estimated Arrival: " + eta + "\n\n" : "\n")
                    + "Please keep your phone available. Thank you for ordering from Godavari's Kitchen!";

            Map<String, Object> textPayload = new HashMap<>();
            textPayload.put("body", message);

            Map<String, Object> messagePayload = new HashMap<>();
            messagePayload.put("messaging_product", "whatsapp");
            messagePayload.put("to", sanitizedPhone);
            messagePayload.put("type", "text");
            messagePayload.put("text", textPayload);

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(whatsappAccessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);

            var entity = new HttpEntity<>(messagePayload, headers);
            String url = whatsappApiUrl + "/" + whatsappPhoneNumberId + "/messages";

            ResponseEntity<String> response = new RestTemplate().exchange(
                    url, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("WhatsApp API accepted Out for Delivery notification for assignment: {}",
                        assignment.getId());
            } else {
                log.warn("WhatsApp API did not accept Out for Delivery notification for assignment: {}. HTTP status: {}",
                        assignment.getId(), response.getStatusCode());
            }
        } catch (Exception ex) {
            // Notification failure must not undo the delivery status transition.
            log.error("Out for Delivery WhatsApp notification failed for assignment {}",
                    assignment.getId(), ex);
        }
    }

    // =========================================================================
    // #257 DELIVERED WHATSAPP NOTIFICATION
    // =========================================================================
    private void sendDeliveredWhatsAppNotification(DeliveryAssignment assignment) {
        if (!whatsappEnabled) {
            log.info("WhatsApp disabled. Delivered notification skipped for assignment: {}",
                    assignment.getId());
            return;
        }

        if (whatsappPhoneNumberId == null || whatsappPhoneNumberId.isBlank()
                || whatsappAccessToken == null || whatsappAccessToken.isBlank()) {
            log.warn("WhatsApp configuration incomplete. Delivered notification skipped for assignment: {}",
                    assignment.getId());
            return;
        }

        if (assignment.getCustomerPhone() == null || assignment.getCustomerPhone().isBlank()) {
            log.warn("Customer phone missing for Delivered notification, assignment: {}",
                    assignment.getId());
            return;
        }

        String sanitizedPhone = assignment.getCustomerPhone().replaceAll("[^0-9]", "");
        if (sanitizedPhone.isBlank()) {
            log.warn("Invalid customer phone number for Delivered notification, assignment: {}",
                    assignment.getId());
            return;
        }

        try {
            String deliveredTime = formatIst(assignment.getDeliveredAt());
            String message = "Namaste " + assignment.getCustomerName() + "!\n\n"
                    + "Your order #" + assignment.getReferenceOrderId()
                    + " has been DELIVERED.\n\n"
                    + "Delivered By: " + assignment.getDeliveryPartner().getFullName() + "\n"
                    + (deliveredTime != null ? "Delivered At: " + deliveredTime + "\n\n" : "\n")
                    + "We hope you enjoy your meal from Godavari's Kitchen! Please rate your experience in the app.";

            Map<String, Object> textPayload = new HashMap<>();
            textPayload.put("body", message);

            Map<String, Object> messagePayload = new HashMap<>();
            messagePayload.put("messaging_product", "whatsapp");
            messagePayload.put("to", sanitizedPhone);
            messagePayload.put("type", "text");
            messagePayload.put("text", textPayload);

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(whatsappAccessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);

            var entity = new HttpEntity<>(messagePayload, headers);
            String url = whatsappApiUrl + "/" + whatsappPhoneNumberId + "/messages";

            ResponseEntity<String> response = new RestTemplate().exchange(
                    url, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("WhatsApp API accepted Delivered notification for assignment: {}",
                        assignment.getId());
            } else {
                log.warn("WhatsApp API did not accept Delivered notification for assignment: {}. HTTP status: {}",
                        assignment.getId(), response.getStatusCode());
            }
        } catch (Exception ex) {
            // Notification failure must not roll back the completed delivery.
            log.error("Delivered WhatsApp notification failed for assignment {}",
                    assignment.getId(), ex);
        }
    }

    // =========================================================================
    // #170 DELIVERY STATUS
    // =========================================================================
    @Override
    @Transactional
    public DeliveryAssignmentResponse updateDeliveryStatus(Long assignmentId, DeliveryStatusUpdateRequest request) {
        DeliveryAssignment assignment = findAssignmentOrThrow(assignmentId);
        Order checkout = CheckoutDeliveryGuard.lockForRider(em, assignment);
        DeliveryAssignmentStatus target = request.getStatus();
        if (checkout != null && !CheckoutDeliveryGuard.validTransition(assignment.getStatus(), target)) {
            throw CheckoutDeliveryGuard.conflict("Follow accept, pickup, transit and near destination in order.");
        }

        if (target == DeliveryAssignmentStatus.DELIVERED) {
            throw new IllegalArgumentException("Use the /complete endpoint with OTP verification to mark a delivery as DELIVERED");
        }
        if (assignment.getStatus() == DeliveryAssignmentStatus.DELIVERED
                || assignment.getStatus() == DeliveryAssignmentStatus.CANCELLED) {
            throw new IllegalArgumentException("Delivery is already closed with status: " + assignment.getStatus());
        }

        LocalDateTime now = nowIst();
        DeliveryPartner partner = assignment.getDeliveryPartner();

        if (request.getLatitude() != null && request.getLongitude() != null) {
            assignment.setLiveLatitude(request.getLatitude());
            assignment.setLiveLongitude(request.getLongitude());
            assignment.setLastGpsPingAt(now);
            partner.setCurrentLatitude(request.getLatitude());
            partner.setCurrentLongitude(request.getLongitude());
            partner.setLastLocationUpdatedAt(now);
        }

        if (target == DeliveryAssignmentStatus.PICKED_UP && assignment.getPickedUpAt() == null) {
            assignment.setPickedUpAt(now);
            assignment.setGoogleMapsNavigationUrl(buildGoogleMapsNavUrl(
                    assignment.getPickupLatitude(), assignment.getPickupLongitude(),
                    assignment.getDropLatitude(), assignment.getDropLongitude()));
        }

        if (target == DeliveryAssignmentStatus.NEAR_DESTINATION) {
            assignment.setEstimatedArrivalMinutes(2);
            assignment.setEstimatedDeliveryAt(now.plusMinutes(2));
        }

        boolean enteringOutForDelivery = target == DeliveryAssignmentStatus.IN_TRANSIT
                && assignment.getStatus() != DeliveryAssignmentStatus.IN_TRANSIT;

        assignment.setStatus(target);
        partnerRepository.save(partner);
        assignmentRepository.save(assignment);

        if (checkout != null && enteringOutForDelivery) {
            checkout.setStatus(OrderStatus.OUT_FOR_DELIVERY);
            User actor = em.find(User.class, partner.getUserId());
            em.persist(AuditLog.builder().user(actor).action("ADMIN_CHECKOUT_STATUS_CHANGED")
                    .entityType("CHECKOUT_ORDER").entityId(checkout.getId().toString())
                    .description("READY → OUT_FOR_DELIVERY | Delivery " + assignment.getDeliveryCode()
                            + " started transit; payment unchanged.").status("SUCCESS").build());
        } else if (enteringOutForDelivery) {
            // Legacy notifications unchanged. Checkout notifications wait for settlement integration.
            sendOutForDeliveryWhatsAppNotification(assignment);
        }

        String notePart = (request.getNote() != null && !request.getNote().isBlank())
                ? " — " + request.getNote().trim() : "";
        recordTrackingLog(assignment, target, "STATUS_" + target.name(),
                "Delivery status updated to " + target.name() + notePart,
                assignment.getLiveLatitude(), assignment.getLiveLongitude(), partner.getFullName());

        return mapToAssignmentResponse(assignment, true);
    }

    // =========================================================================
    // #171 DELIVERY HISTORY
    // =========================================================================
    @Override
    @Transactional(readOnly = true)
    public List<DeliveryAssignmentResponse> getDeliveryHistory(Long partnerId, LocalDate fromDate, LocalDate toDate) {
        findPartnerOrThrow(partnerId);
        List<DeliveryAssignment> list;
        if (fromDate != null && toDate != null) {
            list = assignmentRepository.findByDeliveryPartnerIdAndStatusAndDeliveredAtBetweenOrderByDeliveredAtDesc(
                    partnerId,
                    DeliveryAssignmentStatus.DELIVERED,
                    fromDate.atStartOfDay(),
                    toDate.atTime(LocalTime.MAX));
        } else {
            list = assignmentRepository.findByDeliveryPartnerIdOrderByAssignedAtDesc(partnerId)
                    .stream()
                    .filter(a -> a.getStatus() == DeliveryAssignmentStatus.DELIVERED
                            || a.getStatus() == DeliveryAssignmentStatus.CANCELLED
                            || a.getStatus() == DeliveryAssignmentStatus.REJECTED)
                    .collect(Collectors.toList());
        }
        return list.stream()
                .map(a -> mapToAssignmentResponse(a, false))
                .collect(Collectors.toList());
    }

    // =========================================================================
    // #172 DELIVERY RATINGS
    // =========================================================================
    @Override
    @Transactional
    public DeliveryAssignmentResponse rateDelivery(Long assignmentId, DeliveryRatingRequest request) {
        DeliveryAssignment assignment = findAssignmentOrThrow(assignmentId);
        if (assignment.getStatus() != DeliveryAssignmentStatus.DELIVERED) {
            throw new IllegalArgumentException("Ratings can only be submitted after delivery is DELIVERED");
        }
        if (assignment.getCustomerRating() != null) {
            throw new IllegalArgumentException("This delivery has already been rated (" + assignment.getCustomerRating() + " stars)");
        }

        assignment.setCustomerRating(request.getRating());
        assignment.setCustomerFeedback(request.getFeedback());
        assignmentRepository.save(assignment);

        DeliveryPartner partner = assignment.getDeliveryPartner();
        int prevCount = partner.getTotalRatingsCount() != null ? partner.getTotalRatingsCount() : 0;
        double prevAvg = partner.getAverageRating() != null ? partner.getAverageRating() : 5.0;
        double newAvg = prevCount == 0
                ? request.getRating().doubleValue()
                : ((prevAvg * prevCount) + request.getRating()) / (prevCount + 1);

        partner.setTotalRatingsCount(prevCount + 1);
        partner.setAverageRating(Math.round(newAvg * 100.0) / 100.0);
        partnerRepository.save(partner);

        recordTrackingLog(assignment, DeliveryAssignmentStatus.DELIVERED, "CUSTOMER_RATED",
                "Customer rated delivery " + request.getRating() + "/5 stars"
                        + (request.getFeedback() != null ? ": \"" + request.getFeedback() + "\"" : ""),
                assignment.getDropLatitude(), assignment.getDropLongitude(), assignment.getCustomerName());

        return mapToAssignmentResponse(assignment, true);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryRatingsSummaryResponse getPartnerRatingsSummary(Long partnerId) {
        DeliveryPartner partner = findPartnerOrThrow(partnerId);
        List<DeliveryAssignment> ratedDeliveries = assignmentRepository
                .findByDeliveryPartnerIdAndStatusOrderByDeliveredAtDesc(partnerId, DeliveryAssignmentStatus.DELIVERED)
                .stream()
                .filter(a -> a.getCustomerRating() != null)
                .collect(Collectors.toList());

        Map<Integer, Long> distribution = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            final int s = star;
            distribution.put(s, ratedDeliveries.stream().filter(a -> a.getCustomerRating() == s).count());
        }

        int fiveStar = distribution.get(5).intValue();
        int fourStar = distribution.get(4).intValue();
        int threeOrBelow = (int) ratedDeliveries.stream().filter(a -> a.getCustomerRating() <= 3).count();

        List<DeliveryRatingItemResponse> recentReviews = ratedDeliveries.stream()
                .limit(10)
                .map(a -> DeliveryRatingItemResponse.builder()
                        .assignmentId(a.getId())
                        .deliveryCode(a.getDeliveryCode())
                        .referenceOrderId(a.getReferenceOrderId())
                        .customerName(a.getCustomerName())
                        .rating(a.getCustomerRating())
                        .feedback(a.getCustomerFeedback())
                        .deliveredAt(formatIst(a.getDeliveredAt()))
                        .build())
                .collect(Collectors.toList());

        return DeliveryRatingsSummaryResponse.builder()
                .partnerId(partner.getId())
                .partnerCode(partner.getPartnerCode())
                .partnerName(partner.getFullName())
                .averageRating(partner.getAverageRating())
                .totalRatingsCount(partner.getTotalRatingsCount())
                .fiveStarCount(fiveStar)
                .fourStarCount(fourStar)
                .threeOrBelowCount(threeOrBelow)
                .ratingDistribution(distribution)
                .recentReviews(recentReviews)
                .build();
    }

    // =========================================================================
    // #173 EARNINGS SUMMARY
    // =========================================================================
    @Override
    @Transactional(readOnly = true)
    public DeliveryEarningsSummaryResponse getPartnerEarningsSummary(Long partnerId) {
        DeliveryPartner partner = findPartnerOrThrow(partnerId);
        List<DeliveryAssignment> completed = assignmentRepository
                .findByDeliveryPartnerIdAndStatusOrderByDeliveredAtDesc(partnerId, DeliveryAssignmentStatus.DELIVERED);

        LocalDate today = LocalDate.now(IST_ZONE);
        BigDecimal todayEarnings = BigDecimal.ZERO;
        int todayCount = 0;
        BigDecimal totalBase = BigDecimal.ZERO;
        BigDecimal totalSurge = BigDecimal.ZERO;
        BigDecimal totalTips = BigDecimal.ZERO;

        for (DeliveryAssignment a : completed) {
            BigDecimal base = a.getDeliveryFeeEarned() != null ? a.getDeliveryFeeEarned() : BigDecimal.ZERO;
            BigDecimal surge = a.getSurgeBonus() != null ? a.getSurgeBonus() : BigDecimal.ZERO;
            BigDecimal tip = a.getTipAmount() != null ? a.getTipAmount() : BigDecimal.ZERO;
            BigDecimal tripTotal = base.add(surge).add(tip);

            totalBase = totalBase.add(base);
            totalSurge = totalSurge.add(surge);
            totalTips = totalTips.add(tip);

            if (a.getDeliveredAt() != null && a.getDeliveredAt().toLocalDate().equals(today)) {
                todayEarnings = todayEarnings.add(tripTotal);
                todayCount++;
            }
        }

        List<TripEarningBreakdown> breakdowns = completed.stream()
                .limit(15)
                .map(a -> {
                    BigDecimal base = a.getDeliveryFeeEarned() != null ? a.getDeliveryFeeEarned() : BigDecimal.ZERO;
                    BigDecimal surge = a.getSurgeBonus() != null ? a.getSurgeBonus() : BigDecimal.ZERO;
                    BigDecimal tip = a.getTipAmount() != null ? a.getTipAmount() : BigDecimal.ZERO;
                    return TripEarningBreakdown.builder()
                            .assignmentId(a.getId())
                            .deliveryCode(a.getDeliveryCode())
                            .referenceOrderId(a.getReferenceOrderId())
                            .baseFee(base.setScale(2, RoundingMode.HALF_UP))
                            .surgeBonus(surge.setScale(2, RoundingMode.HALF_UP))
                            .tipAmount(tip.setScale(2, RoundingMode.HALF_UP))
                            .tripTotal(base.add(surge).add(tip).setScale(2, RoundingMode.HALF_UP))
                            .deliveredAt(formatIst(a.getDeliveredAt()))
                            .build();
                })
                .collect(Collectors.toList());

        return DeliveryEarningsSummaryResponse.builder()
                .partnerId(partner.getId())
                .partnerCode(partner.getPartnerCode())
                .partnerName(partner.getFullName())
                .upiId(partner.getUpiId())
                .bankAccountMasked(partner.getBankAccountMasked())
                .totalCompletedDeliveries(completed.size())
                .todayEarnings(todayEarnings.setScale(2, RoundingMode.HALF_UP))
                .todayDeliveriesCount(todayCount)
                .totalBaseDeliveryFees(totalBase.setScale(2, RoundingMode.HALF_UP))
                .totalSurgeBonuses(totalSurge.setScale(2, RoundingMode.HALF_UP))
                .totalCustomerTips(totalTips.setScale(2, RoundingMode.HALF_UP))
                .lifetimeEarnings(partner.getTotalEarnings().setScale(2, RoundingMode.HALF_UP))
                .pendingPayoutBalance(partner.getPendingPayoutBalance().setScale(2, RoundingMode.HALF_UP))
                .recentTripEarnings(breakdowns)
                .build();
    }

    // =========================================================================
    // #174 AVAILABILITY TOGGLE
    // =========================================================================
    @Override
    @Transactional
    public DeliveryPartnerProfileResponse toggleAvailability(Long partnerId, AvailabilityToggleRequest request) {
        DeliveryPartner partner = findPartnerOrThrow(partnerId);
        em.refresh(partner, LockModeType.PESSIMISTIC_WRITE);
        boolean available = Boolean.TRUE.equals(request.getAvailableForOrders());
        if (!Boolean.TRUE.equals(partner.getActive())) {
            throw new IllegalArgumentException("Delivery partner account is deactivated");
        }
        if (available && (partner.getVehicleNumber() == null
                || partner.getVehicleNumber().isBlank()
                || "NOT PROVIDED".equalsIgnoreCase(partner.getVehicleNumber()))) {
            throw new IllegalArgumentException("Complete your vehicle details before going online");
        }

        if (!available) {
            long activeCount = assignmentRepository
                    .findByDeliveryPartnerIdAndStatusInOrderByAssignedAtDesc(partnerId, ACTIVE_ASSIGNMENT_STATUSES)
                    .size();
            if (activeCount > 0) {
                throw new IllegalArgumentException("Cannot go offline while " + activeCount + " active delivery assignment(s) are in progress");
            }
        }

        partner.setAvailableForOrders(available);
        if (request.getDutyStatus() != null) {
            partner.setDutyStatus(request.getDutyStatus());
        } else {
            partner.setDutyStatus(available ? DeliveryPartnerDutyStatus.ONLINE : DeliveryPartnerDutyStatus.OFFLINE);
        }

        if (request.getCurrentLatitude() != null && request.getCurrentLongitude() != null) {
            partner.setCurrentLatitude(request.getCurrentLatitude());
            partner.setCurrentLongitude(request.getCurrentLongitude());
            partner.setLastLocationUpdatedAt(nowIst());
        }

        return mapToProfileResponse(partnerRepository.save(partner));
    }

    // =========================================================================
    // #175 DELIVERY NOTES
    // =========================================================================
    @Override
    @Transactional
    public DeliveryAssignmentResponse updateDeliveryNotes(Long assignmentId, DeliveryNoteUpdateRequest request) {
        DeliveryAssignment assignment = findAssignmentOrThrow(assignmentId);
        String newNote = request.getNote().trim();

        if (Boolean.TRUE.equals(request.getAppendToExisting())
                && assignment.getDeliveryNotes() != null
                && !assignment.getDeliveryNotes().isBlank()) {
            assignment.setDeliveryNotes(assignment.getDeliveryNotes() + " | " + newNote);
        } else {
            assignment.setDeliveryNotes(newNote);
        }

        assignmentRepository.save(assignment);
        recordTrackingLog(assignment, assignment.getStatus(), "DELIVERY_NOTE_UPDATED",
                "Delivery note updated: \"" + newNote + "\"",
                assignment.getLiveLatitude(), assignment.getLiveLongitude(),
                assignment.getDeliveryPartner().getFullName());

        return mapToAssignmentResponse(assignment, true);
    }

    // =========================================================================
    // #176 OTP VERIFICATION
    // =========================================================================
    @Override
    @Transactional
    public DeliveryAssignmentResponse verifyDeliveryOtp(Long assignmentId, DeliveryOtpVerifyRequest request) {
        DeliveryAssignment assignment = findAssignmentOrThrow(assignmentId);
        Order checkout = CheckoutDeliveryGuard.lockForRider(em, assignment);
        if (checkout != null) {
            if (assignment.getStatus() != DeliveryAssignmentStatus.NEAR_DESTINATION) {
                throw CheckoutDeliveryGuard.conflict("Customer OTP can only be verified near the destination.");
            }
            if (Boolean.TRUE.equals(assignment.getOtpVerified())) {
                return mapToAssignmentResponse(assignment, true);
            }
        }
        if (request == null || request.getOtp() == null || !request.getOtp().trim().matches("\\d{4}")) {
            throw new IllegalArgumentException("Enter a valid 4-digit customer delivery OTP.");
        }
        if (assignment.getStatus() == DeliveryAssignmentStatus.DELIVERED
                || assignment.getStatus() == DeliveryAssignmentStatus.CANCELLED) {
            throw new IllegalArgumentException("Delivery is already closed");
        }

        if (assignment.getDeliveryOtp() == null || !assignment.getDeliveryOtp().equals(request.getOtp().trim())) {
            throw new IllegalArgumentException("Invalid 4-digit customer delivery OTP. Please ask the customer to verify.");
        }

        LocalDateTime now = nowIst();
        assignment.setOtpVerified(true);
        assignment.setOtpVerifiedAt(now);
        if (request.getLatitude() != null && request.getLongitude() != null) {
            assignment.setLiveLatitude(request.getLatitude());
            assignment.setLiveLongitude(request.getLongitude());
            assignment.setLastGpsPingAt(now);
        }
        assignmentRepository.save(assignment);

        recordTrackingLog(assignment, assignment.getStatus(), "OTP_VERIFIED",
                "Customer 4-digit handover OTP verified successfully",
                assignment.getLiveLatitude(), assignment.getLiveLongitude(),
                assignment.getDeliveryPartner().getFullName());

        return mapToAssignmentResponse(assignment, true);
    }

    // =========================================================================
    // #177 COMPLETE DELIVERY
    // =========================================================================
    @Override
    @Transactional
    public DeliveryAssignmentResponse completeDelivery(Long assignmentId, CompleteDeliveryRequest request) {
        DeliveryAssignment assignment = findAssignmentOrThrow(assignmentId);
        Order checkout = CheckoutDeliveryGuard.lockForRider(em, assignment);
        if (checkout != null) {
            if (assignment.getStatus() != DeliveryAssignmentStatus.NEAR_DESTINATION
                    || !Boolean.TRUE.equals(assignment.getOtpVerified())
                    || request == null || !Boolean.TRUE.equals(request.getCodCollected())) {
                throw CheckoutDeliveryGuard.conflict("Verified OTP and confirmed cash collection are required at handover.");
            }
            com.godavariskitchen.util.CheckoutFulfillmentGuard.settleCash(
                    em, checkout, assignment, nowIst());
            checkout.setStatus(OrderStatus.DELIVERED);
            User actor = em.find(User.class, assignment.getDeliveryPartner().getUserId());
            em.persist(AuditLog.builder().user(actor).action("CHECKOUT_COD_SETTLED")
                    .entityType("CHECKOUT_ORDER").entityId(checkout.getId().toString())
                    .description("Cash balance collected; delivery " + assignment.getDeliveryCode())
                    .status("SUCCESS").build());
        }
        if (assignment.getStatus() == DeliveryAssignmentStatus.DELIVERED) {
            throw new IllegalArgumentException("This delivery is already marked as DELIVERED");
        }
        if (assignment.getStatus() == DeliveryAssignmentStatus.REJECTED
                || assignment.getStatus() == DeliveryAssignmentStatus.CANCELLED) {
            throw new IllegalArgumentException("Cannot complete a " + assignment.getStatus() + " delivery");
        }

        LocalDateTime now = nowIst();
        if (!Boolean.TRUE.equals(assignment.getOtpVerified())) {
            if (request == null || request.getOtp() == null || request.getOtp().isBlank()) {
                throw new IllegalArgumentException("Customer delivery OTP must be verified before completing delivery");
            }
            if (!assignment.getDeliveryOtp().equals(request.getOtp().trim())) {
                throw new IllegalArgumentException("Invalid customer delivery OTP");
            }
            assignment.setOtpVerified(true);
            assignment.setOtpVerifiedAt(now);
        }

        if (Boolean.TRUE.equals(assignment.getCashOnDelivery())) {
            if (request == null || !Boolean.TRUE.equals(request.getCodCollected())) {
                throw new IllegalArgumentException("Cash on Delivery amount of ₹" + assignment.getCodAmountToCollect()
                        + " must be confirmed as collected before completing delivery");
            }
        }

        DeliveryPartner partner = assignment.getDeliveryPartner();
        if (request != null && request.getLatitude() != null && request.getLongitude() != null) {
            assignment.setLiveLatitude(request.getLatitude());
            assignment.setLiveLongitude(request.getLongitude());
            partner.setCurrentLatitude(request.getLatitude());
            partner.setCurrentLongitude(request.getLongitude());
            partner.setLastLocationUpdatedAt(now);
        } else {
            assignment.setLiveLatitude(assignment.getDropLatitude());
            assignment.setLiveLongitude(assignment.getDropLongitude());
        }

        assignment.setStatus(DeliveryAssignmentStatus.DELIVERED);
        assignment.setDeliveredAt(now);
        assignment.setLastGpsPingAt(now);
        assignmentRepository.save(assignment);

        BigDecimal tripPayout = assignment.getDeliveryFeeEarned()
                .add(assignment.getSurgeBonus())
                .add(assignment.getTipAmount());

        partner.setCompletedDeliveriesCount(partner.getCompletedDeliveriesCount() + 1);
        partner.setTotalEarnings(partner.getTotalEarnings().add(tripPayout));
        partner.setPendingPayoutBalance(partner.getPendingPayoutBalance().add(tripPayout));

        long remainingActive = assignmentRepository
                .findByDeliveryPartnerIdAndStatusInOrderByAssignedAtDesc(partner.getId(), ACTIVE_ASSIGNMENT_STATUSES)
                .size();
        if (remainingActive == 0 && Boolean.TRUE.equals(partner.getAvailableForOrders())) {
            partner.setDutyStatus(DeliveryPartnerDutyStatus.ONLINE);
        }
        partnerRepository.save(partner);

        // FEATURE #257 - DELIVERED WHATSAPP NOTIFICATION
        if (checkout == null) sendDeliveredWhatsAppNotification(assignment);

        String notePart = (request != null && request.getHandoverNote() != null && !request.getHandoverNote().isBlank())
                ? " | Note: " + request.getHandoverNote().trim() : "";
        recordTrackingLog(assignment, DeliveryAssignmentStatus.DELIVERED, "DELIVERY_COMPLETED",
                "Order #" + assignment.getReferenceOrderId() + " delivered to " + assignment.getCustomerName()
                        + " — Trip payout ₹" + tripPayout.setScale(2, RoundingMode.HALF_UP) + " credited" + notePart,
                assignment.getLiveLatitude(), assignment.getLiveLongitude(), partner.getFullName());

        return mapToAssignmentResponse(assignment, true);
    }

    // =========================================================================
    // #178 PROFILE MANAGEMENT
    // =========================================================================
    @Override
    @Transactional(readOnly = true)
    public DeliveryPartnerProfileResponse getPartnerProfile(Long partnerId) {
        return mapToProfileResponse(findPartnerOrThrow(partnerId));
    }

    @Override
    @Transactional
    public DeliveryPartnerProfileResponse updatePartnerProfile(Long partnerId, DeliveryPartnerProfileUpdateRequest request) {
        DeliveryPartner partner = findPartnerOrThrow(partnerId);

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            partner.setFullName(request.getFullName().trim());
        }
        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            String newPhone = request.getPhone().trim();
            if (!newPhone.equals(partner.getPhone()) && partnerRepository.existsByPhone(newPhone)) {
                throw new IllegalArgumentException("Phone number is already registered with another partner");
            }
            partner.setPhone(newPhone);
        }
        if (request.getVehicleType() != null) {
            partner.setVehicleType(request.getVehicleType());
        }
        if (request.getVehicleNumber() != null && !request.getVehicleNumber().isBlank()) {
            partner.setVehicleNumber(request.getVehicleNumber().trim().toUpperCase());
        }
        if (request.getDrivingLicenseNumber() != null) {
            partner.setDrivingLicenseNumber(request.getDrivingLicenseNumber().trim());
        }
        if (request.getAssignedZone() != null && !request.getAssignedZone().isBlank()) {
            partner.setAssignedZone(request.getAssignedZone().trim());
        }
        if (request.getUpiId() != null) {
            partner.setUpiId(request.getUpiId().trim());
        }
        if (request.getBankAccountMasked() != null) {
            partner.setBankAccountMasked(request.getBankAccountMasked().trim());
        }
        if (request.getEmergencyContactPhone() != null) {
            partner.setEmergencyContactPhone(request.getEmergencyContactPhone().trim());
        }
        if (request.getProfileImageUrl() != null) {
            partner.setProfileImageUrl(request.getProfileImageUrl().trim());
        }

        return mapToProfileResponse(partnerRepository.save(partner));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryPartnerProfileResponse> getAllAvailablePartners() {
        return partnerRepository.findByActiveTrueAndAvailableForOrdersTrueOrderByAverageRatingDesc()
                .stream()
                .map(this::mapToProfileResponse)
                .collect(Collectors.toList());
    }

    // =========================================================================
    // MAPPERS
    // =========================================================================
    private DeliveryPartnerProfileResponse mapToProfileResponse(DeliveryPartner p) {
        return DeliveryPartnerProfileResponse.builder()
                .id(p.getId())
                .partnerCode(p.getPartnerCode())
                .fullName(p.getFullName())
                .phone(p.getPhone())
                .email(p.getEmail())
                .vehicleType(p.getVehicleType())
                .vehicleNumber(p.getVehicleNumber())
                .drivingLicenseNumber(p.getDrivingLicenseNumber())
                .assignedZone(p.getAssignedZone())
                .upiId(p.getUpiId())
                .bankAccountMasked(p.getBankAccountMasked())
                .emergencyContactPhone(p.getEmergencyContactPhone())
                .profileImageUrl(p.getProfileImageUrl())
                .availableForOrders(p.getAvailableForOrders())
                .dutyStatus(p.getDutyStatus())
                .currentLatitude(p.getCurrentLatitude())
                .currentLongitude(p.getCurrentLongitude())
                .lastLocationUpdatedAt(formatIst(p.getLastLocationUpdatedAt()))
                .averageRating(p.getAverageRating())
                .totalRatingsCount(p.getTotalRatingsCount())
                .completedDeliveriesCount(p.getCompletedDeliveriesCount())
                .perDeliveryBasePay(p.getPerDeliveryBasePay().setScale(2, RoundingMode.HALF_UP))
                .totalEarnings(p.getTotalEarnings().setScale(2, RoundingMode.HALF_UP))
                .pendingPayoutBalance(p.getPendingPayoutBalance().setScale(2, RoundingMode.HALF_UP))
                .active(p.getActive())
                .lastLoginAt(formatIst(p.getLastLoginAt()))
                .createdAt(formatIst(p.getCreatedAt()))
                .build();
    }

    private DeliveryAssignmentResponse mapToAssignmentResponse(DeliveryAssignment a, boolean includeLogs) {
        LocalDateTime now = nowIst();
        Integer remainingMins = null;
        if (a.getStatus() != DeliveryAssignmentStatus.DELIVERED
                && a.getStatus() != DeliveryAssignmentStatus.CANCELLED
                && a.getStatus() != DeliveryAssignmentStatus.REJECTED
                && a.getEstimatedDeliveryAt() != null) {
            long diff = Duration.between(now, a.getEstimatedDeliveryAt()).toMinutes();
            remainingMins = (int) Math.max(0, diff);
        }

        BigDecimal base = a.getDeliveryFeeEarned() != null ? a.getDeliveryFeeEarned() : BigDecimal.ZERO;
        BigDecimal surge = a.getSurgeBonus() != null ? a.getSurgeBonus() : BigDecimal.ZERO;
        BigDecimal tip = a.getTipAmount() != null ? a.getTipAmount() : BigDecimal.ZERO;

        List<DeliveryTrackingLogResponse> logs = List.of();
        if (includeLogs) {
            logs = trackingLogRepository.findByDeliveryAssignmentIdOrderByEventTimeAsc(a.getId())
                    .stream()
                    .sorted(Comparator.comparing(DeliveryTrackingLog::getId))
                    .map(l -> DeliveryTrackingLogResponse.builder()
                            .id(l.getId())
                            .status(l.getStatus())
                            .eventType(l.getEventType())
                            .description(l.getDescription())
                            .latitude(l.getLatitude())
                            .longitude(l.getLongitude())
                            .performedBy(l.getPerformedBy())
                            .eventTime(formatIst(l.getEventTime()))
                            .build())
                    .collect(Collectors.toList());
        }

        return DeliveryAssignmentResponse.builder()
                .id(a.getId())
                .deliveryCode(a.getDeliveryCode())
                .partnerId(a.getDeliveryPartner().getId())
                .partnerCode(a.getDeliveryPartner().getPartnerCode())
                .partnerName(a.getDeliveryPartner().getFullName())
                .partnerPhone(a.getDeliveryPartner().getPhone())
                .referenceOrderId(a.getReferenceOrderId())
                .kotNumber(a.getKotNumber())
                .customerName(a.getCustomerName())
                .customerPhone(a.getCustomerPhone())
                .orderItemsSummary(a.getOrderItemsSummary())
                .orderAmount(a.getOrderAmount().setScale(2, RoundingMode.HALF_UP))
                .cashOnDelivery(a.getCashOnDelivery())
                .codAmountToCollect(a.getCodAmountToCollect() != null
                        ? a.getCodAmountToCollect().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO)
                .pickupAddress(a.getPickupAddress())
                .pickupLatitude(a.getPickupLatitude())
                .pickupLongitude(a.getPickupLongitude())
                .dropAddress(a.getDropAddress())
                .dropLandmark(a.getDropLandmark())
                .dropLatitude(a.getDropLatitude())
                .dropLongitude(a.getDropLongitude())
                .liveLatitude(a.getLiveLatitude())
                .liveLongitude(a.getLiveLongitude())
                .lastGpsPingAt(formatIst(a.getLastGpsPingAt()))
                .googleMapsNavigationUrl(a.getGoogleMapsNavigationUrl())
                .estimatedDistanceKm(a.getEstimatedDistanceKm())
                .estimatedArrivalMinutes(a.getEstimatedArrivalMinutes())
                .remainingMinutes(remainingMins)
                .estimatedDeliveryAt(formatIst(a.getEstimatedDeliveryAt()))
                .status(a.getStatus())
                .deliveryNotes(a.getDeliveryNotes())
                .rejectionReason(a.getRejectionReason())
                .deliveryOtp(CheckoutDeliveryGuard.reserved(a.getKotNumber()) ? null : a.getDeliveryOtp())
                .otpVerified(a.getOtpVerified())
                .otpVerifiedAt(formatIst(a.getOtpVerifiedAt()))
                .deliveryFeeEarned(base.setScale(2, RoundingMode.HALF_UP))
                .tipAmount(tip.setScale(2, RoundingMode.HALF_UP))
                .surgeBonus(surge.setScale(2, RoundingMode.HALF_UP))
                .totalPayoutForTrip(base.add(surge).add(tip).setScale(2, RoundingMode.HALF_UP))
                .customerRating(a.getCustomerRating())
                .customerFeedback(a.getCustomerFeedback())
                .assignedAt(formatIst(a.getAssignedAt()))
                .acceptedAt(formatIst(a.getAcceptedAt()))
                .pickedUpAt(formatIst(a.getPickedUpAt()))
                .deliveredAt(formatIst(a.getDeliveredAt()))
                .trackingLogs(logs)
                .build();
    }
}