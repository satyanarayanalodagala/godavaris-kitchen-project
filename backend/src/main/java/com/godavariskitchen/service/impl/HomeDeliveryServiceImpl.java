package com.godavariskitchen.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
import com.godavariskitchen.entity.CustomerDeliveryAddress;
import com.godavariskitchen.entity.DeliveryFeedback;
import com.godavariskitchen.entity.DeliveryTimelineEvent;
import com.godavariskitchen.entity.DeliveryZone;
import com.godavariskitchen.entity.HomeDelivery;
import com.godavariskitchen.entity.OrderOnline;
import com.godavariskitchen.entity.OrderOnlineStatus;
import com.godavariskitchen.enums.AddressLabel;
import com.godavariskitchen.enums.DeliveryStatus;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.CustomerDeliveryAddressRepository;
import com.godavariskitchen.repository.DeliveryFeedbackRepository;
import com.godavariskitchen.repository.DeliveryTimelineEventRepository;
import com.godavariskitchen.repository.DeliveryZoneRepository;
import com.godavariskitchen.repository.HomeDeliveryRepository;
import com.godavariskitchen.repository.OrderOnlineRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.HomeDeliveryService;
import com.godavariskitchen.service.WhatsAppService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class HomeDeliveryServiceImpl implements HomeDeliveryService {

    // Godavari's Kitchen Main Cloud & Dine-In Hub (Whitefield, Bengaluru)
    private static final String KITCHEN_HUB_NAME = "Godavari's Kitchen - Whitefield Flagship Hub, Bengaluru";
    private static final double KITCHEN_LATITUDE = 12.9698;
    private static final double KITCHEN_LONGITUDE = 77.7500;
    private static final double DEFAULT_MAX_RADIUS_KM = 15.0;
    private static final double AVERAGE_CITY_SPEED_KMPH = 24.0;
    private static final BigDecimal PACKAGING_FEE = new BigDecimal("20.00");
    private static final BigDecimal CGST_RATE = new BigDecimal("0.025");
    private static final BigDecimal SGST_RATE = new BigDecimal("0.025");
    private static final DateTimeFormatter INDIAN_12HR_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm:ss a");

    private final CustomerDeliveryAddressRepository addressRepository;
    private final DeliveryZoneRepository zoneRepository;
    private final HomeDeliveryRepository deliveryRepository;
    private final DeliveryTimelineEventRepository timelineRepository;
    private final DeliveryFeedbackRepository feedbackRepository;
    private final OrderOnlineRepository orderOnlineRepository;
    private final UserRepository userRepository;
    private final WhatsAppService whatsAppService;

    private final SecureRandom secureRandom = new SecureRandom();

    // ==========================================
    // FEATURE #116: DELIVERY ADDRESS
    // ==========================================
    @Override
    @Transactional
    public DeliveryAddressResponse saveDeliveryAddress(DeliveryAddressRequest request) {
        if (request.getCustomerId() == null || request.getCustomerId() <= 0) {
            throw new IllegalArgumentException("Valid Customer ID is required");
        }

        double[] resolvedCoords = resolveCoordinates(
                request.getLatitude(), request.getLongitude(), request.getPincode());

        List<CustomerDeliveryAddress> existing = addressRepository
                .findByCustomerIdAndActiveTrueOrderByDefaultAddressDescUpdatedAtDesc(request.getCustomerId());

        boolean makeDefault = Boolean.TRUE.equals(request.getDefaultAddress()) || existing.isEmpty();

        if (makeDefault && !existing.isEmpty()) {
            for (CustomerDeliveryAddress addr : existing) {
                if (Boolean.TRUE.equals(addr.getDefaultAddress())) {
                    addr.setDefaultAddress(false);
                    addressRepository.save(addr);
                }
            }
        }

        CustomerDeliveryAddress address = CustomerDeliveryAddress.builder()
                .customerId(request.getCustomerId())
                .label(request.getLabel() != null ? request.getLabel() : AddressLabel.HOME)
                .recipientName(request.getRecipientName().trim())
                .contactPhone(request.getContactPhone().trim())
                .flatOrHouseNo(request.getFlatOrHouseNo().trim())
                .streetAddress(request.getStreetAddress().trim())
                .landmark(request.getLandmark() != null ? request.getLandmark().trim() : null)
                .area(request.getArea().trim())
                .city(request.getCity().trim())
                .pincode(request.getPincode().trim())
                .latitude(resolvedCoords[0])
                .longitude(resolvedCoords[1])
                .defaultAddress(makeDefault)
                .active(true)
                .build();

        CustomerDeliveryAddress saved = addressRepository.save(address);
        return mapToAddressResponse(saved);
    }

    private double[] resolveCoordinates(Double latitude, Double longitude, String pincode) {
        if (latitude != null && longitude != null) {
            return new double[] { latitude, longitude };
        }
        String pin = pincode != null ? pincode.trim() : "";
        return switch (pin) {
            case "560066" -> new double[] { 12.9766, 77.7412 }; // Whitefield / ITPL
            case "560048" -> new double[] { 12.9915, 77.6879 }; // Mahadevapura / Hoodi
            case "560067" -> new double[] { 13.0012, 77.7640 }; // Kadugodi / Seegehalli
            case "560037" -> new double[] { 12.9591, 77.6974 }; // Marathahalli / Brookefield
            case "560087" -> new double[] { 12.9365, 77.7445 }; // Varthur / Gunjur
            case "560038" -> new double[] { 12.9784, 77.6408 }; // Indiranagar
            default -> new double[] { 12.9650, 77.7350 };       // Default Whitefield Vicinity
        };
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryAddressResponse> getCustomerAddresses(Long customerId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("Valid Customer ID is required");
        }

        return addressRepository
                .findByCustomerIdAndActiveTrueOrderByDefaultAddressDescUpdatedAtDesc(customerId)
                .stream()
                .map(this::mapToAddressResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeliveryAddressResponse setDefaultAddress(Long addressId) {
        CustomerDeliveryAddress target = addressRepository.findByIdAndActiveTrue(addressId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery address not found with ID: " + addressId));

        List<CustomerDeliveryAddress> customerAddresses = addressRepository
                .findByCustomerIdAndActiveTrueOrderByDefaultAddressDescUpdatedAtDesc(target.getCustomerId());

        for (CustomerDeliveryAddress addr : customerAddresses) {
            addr.setDefaultAddress(addr.getId().equals(addressId));
            addressRepository.save(addr);
        }

        target.setDefaultAddress(true);
        return mapToAddressResponse(addressRepository.save(target));
    }

    // ==========================================
    // FEATURE #117: DELIVERY ZONES
    // ==========================================
    @Override
    @Transactional
    public DeliveryZoneResponse createDeliveryZone(DeliveryZoneRequest request) {
        if (zoneRepository.existsByZoneCodeIgnoreCase(request.getZoneCode().trim())) {
            throw new IllegalArgumentException("Delivery zone already exists with code: " + request.getZoneCode());
        }

        if (request.getMaxDistanceKm() <= request.getMinDistanceKm()) {
            throw new IllegalArgumentException("Maximum distance must be greater than minimum distance");
        }

        DeliveryZone zone = DeliveryZone.builder()
                .zoneCode(request.getZoneCode().trim().toUpperCase())
                .zoneName(request.getZoneName().trim())
                .coveredPincodes(request.getCoveredPincodes().trim())
                .minDistanceKm(request.getMinDistanceKm())
                .maxDistanceKm(request.getMaxDistanceKm())
                .minOrderAmount(request.getMinOrderAmount().setScale(2, RoundingMode.HALF_UP))
                .baseDeliveryFee(request.getBaseDeliveryFee().setScale(2, RoundingMode.HALF_UP))
                .perKmCharge(request.getPerKmCharge().setScale(2, RoundingMode.HALF_UP))
                .freeDeliveryAboveAmount(request.getFreeDeliveryAboveAmount().setScale(2, RoundingMode.HALF_UP))
                .estimatedMinutes(request.getEstimatedMinutes())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        return mapToZoneResponse(zoneRepository.save(zone));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryZoneResponse> getActiveDeliveryZones() {
        return zoneRepository.findByActiveTrueOrderByMinDistanceKmAsc()
                .stream()
                .map(this::mapToZoneResponse)
                .collect(Collectors.toList());
    }

    // ==========================================
    // FEATURE #118: DELIVERY RADIUS
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public DeliveryRadiusCheckResponse checkDeliveryRadius(Double latitude, Double longitude, String pincode) {
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("Destination latitude and longitude are required");
        }

        double distanceKm = calculateHaversineKm(KITCHEN_LATITUDE, KITCHEN_LONGITUDE, latitude, longitude);
        List<DeliveryZone> activeZones = zoneRepository.findByActiveTrueOrderByMinDistanceKmAsc();

        double maxRadius = activeZones.stream()
                .mapToDouble(DeliveryZone::getMaxDistanceKm)
                .max()
                .orElse(DEFAULT_MAX_RADIUS_KM);

        DeliveryZone matchedZone = resolveDeliveryZone(distanceKm, pincode, activeZones);
        boolean withinRadius = distanceKm <= maxRadius && (matchedZone != null || activeZones.isEmpty());

        int estimatedMins = matchedZone != null
                ? matchedZone.getEstimatedMinutes()
                : Math.max(20, (int) Math.ceil((distanceKm / AVERAGE_CITY_SPEED_KMPH) * 60) + 15);

        String message = withinRadius
                ? String.format("Location is %.2f km from %s and serviceable%s.",
                        distanceKm,
                        KITCHEN_HUB_NAME,
                        matchedZone != null ? " under " + matchedZone.getZoneName() + " (" + matchedZone.getZoneCode() + ")" : "")
                : String.format("Location is %.2f km away, exceeding our maximum %.1f km delivery radius.",
                        distanceKm, maxRadius);

        return DeliveryRadiusCheckResponse.builder()
                .kitchenHubName(KITCHEN_HUB_NAME)
                .kitchenLatitude(KITCHEN_LATITUDE)
                .kitchenLongitude(KITCHEN_LONGITUDE)
                .destinationLatitude(latitude)
                .destinationLongitude(longitude)
                .pincode(pincode)
                .distanceKm(distanceKm)
                .maxAllowedRadiusKm(maxRadius)
                .withinDeliveryRadius(withinRadius)
                .matchedZoneId(matchedZone != null ? matchedZone.getId() : null)
                .matchedZoneCode(matchedZone != null ? matchedZone.getZoneCode() : null)
                .matchedZoneName(matchedZone != null ? matchedZone.getZoneName() : null)
                .estimatedDeliveryMinutes(withinRadius ? estimatedMins : null)
                .serviceabilityMessage(message)
                .build();
    }

    // ==========================================
    // FEATURE #119: DELIVERY CHARGES
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public DeliveryChargeResponse calculateDeliveryCharges(
            Double latitude, Double longitude, String pincode, BigDecimal orderSubtotal) {

        if (orderSubtotal == null || orderSubtotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Order subtotal must be greater than zero");
        }

        DeliveryRadiusCheckResponse radiusCheck = checkDeliveryRadius(latitude, longitude, pincode);
        if (!Boolean.TRUE.equals(radiusCheck.getWithinDeliveryRadius())) {
            throw new IllegalArgumentException(radiusCheck.getServiceabilityMessage());
        }

        double distanceKm = radiusCheck.getDistanceKm();
        DeliveryZone zone = radiusCheck.getMatchedZoneId() != null
                ? zoneRepository.findById(radiusCheck.getMatchedZoneId()).orElse(null)
                : null;

        BigDecimal minOrder = zone != null ? zone.getMinOrderAmount() : new BigDecimal("149.00");
        if (orderSubtotal.compareTo(minOrder) < 0) {
            throw new IllegalArgumentException(String.format(
                    "Minimum order amount for this delivery zone is ₹%.2f (current subtotal: ₹%.2f)",
                    minOrder, orderSubtotal));
        }

        BigDecimal freeThreshold = zone != null ? zone.getFreeDeliveryAboveAmount() : new BigDecimal("499.00");
        boolean freeEligible = orderSubtotal.compareTo(freeThreshold) >= 0;

        BigDecimal baseFee = zone != null ? zone.getBaseDeliveryFee() : new BigDecimal("30.00");
        BigDecimal perKm = zone != null ? zone.getPerKmCharge() : new BigDecimal("8.00");

        BigDecimal chargeableKm = BigDecimal.valueOf(Math.max(0.0, distanceKm - 2.0));
        BigDecimal distanceSurcharge = chargeableKm.multiply(perKm).setScale(2, RoundingMode.HALF_UP);

        BigDecimal effectiveBaseFee = freeEligible ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : baseFee;
        BigDecimal effectiveDistanceFee = freeEligible ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : distanceSurcharge;
        BigDecimal packaging = PACKAGING_FEE;

        BigDecimal taxableLogistics = effectiveBaseFee.add(effectiveDistanceFee).add(packaging);
        BigDecimal cgst = taxableLogistics.multiply(CGST_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal sgst = taxableLogistics.multiply(SGST_RATE).setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalCharges = taxableLogistics.add(cgst).add(sgst).setScale(2, RoundingMode.HALF_UP);
        BigDecimal payableGrandTotal = orderSubtotal.add(totalCharges).setScale(2, RoundingMode.HALF_UP);

        String note = freeEligible
                ? String.format("Free delivery applied (order subtotal ₹%.2f >= ₹%.2f). Packaging + GST applicable.", orderSubtotal, freeThreshold)
                : String.format("Add ₹%.2f more to unlock FREE delivery above ₹%.2f.", freeThreshold.subtract(orderSubtotal), freeThreshold);

        return DeliveryChargeResponse.builder()
                .zoneCode(zone != null ? zone.getZoneCode() : "DEFAULT-RADIUS")
                .zoneName(zone != null ? zone.getZoneName() : "Standard Bengaluru Delivery Zone")
                .distanceKm(distanceKm)
                .orderSubtotal(orderSubtotal.setScale(2, RoundingMode.HALF_UP))
                .minOrderAmount(minOrder)
                .freeDeliveryThreshold(freeThreshold)
                .freeDeliveryEligible(freeEligible)
                .baseDeliveryFee(effectiveBaseFee)
                .distanceSurcharge(effectiveDistanceFee)
                .packagingCharge(packaging)
                .cgstAmount(cgst)
                .sgstAmount(sgst)
                .totalDeliveryCharges(totalCharges)
                .payableOrderGrandTotal(payableGrandTotal)
                .breakdownNote(note)
                .build();
    }

    // ==========================================
    // FEATURE #120: SCHEDULE DELIVERY
    // ==========================================
    @Override
    @Transactional
    public HomeDeliveryResponse createAndScheduleDelivery(DeliveryDispatchRequest request) {
        if (request.getCustomerId() == null || request.getCustomerId() <= 0) {
            throw new IllegalArgumentException("Valid Customer ID is required");
        }

        CustomerDeliveryAddress address = addressRepository.findByIdAndActiveTrue(request.getAddressId())
                .orElseThrow(() -> new ResourceNotFoundException("Saved delivery address not found with ID: " + request.getAddressId()));

        if (!address.getCustomerId().equals(request.getCustomerId())) {
            throw new IllegalArgumentException("Address ID " + request.getAddressId() + " does not belong to Customer ID " + request.getCustomerId());
        }

        BigDecimal subtotal = request.getOrderSubtotal();
        if (request.getOrderOnlineId() != null) {
            OrderOnline onlineOrder = orderOnlineRepository.findById(request.getOrderOnlineId())
                    .orElseThrow(() -> new ResourceNotFoundException("Online order not found with ID: " + request.getOrderOnlineId()));

            if (deliveryRepository.findByOrderOnlineId(request.getOrderOnlineId()).isPresent()) {
                throw new IllegalArgumentException("Delivery dispatch already exists for Online Order ID: " + request.getOrderOnlineId());
            }

            if (subtotal == null) {
                subtotal = onlineOrder.getTotalAmount();
            }
        }

        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Order subtotal is required when not linked to an existing online order");
        }

        boolean isScheduled = request.getScheduledDeliveryTime() != null;
        if (isScheduled && request.getScheduledDeliveryTime().isBefore(LocalDateTime.now().plusMinutes(30))) {
            throw new IllegalArgumentException("Scheduled delivery time must be at least 30 minutes from now");
        }

        DeliveryRadiusCheckResponse radiusCheck = checkDeliveryRadius(
                address.getLatitude(), address.getLongitude(), address.getPincode());
        DeliveryChargeResponse charges = calculateDeliveryCharges(
                address.getLatitude(), address.getLongitude(), address.getPincode(), subtotal);

        int initialEtaMinutes = radiusCheck.getEstimatedDeliveryMinutes() != null
                ? radiusCheck.getEstimatedDeliveryMinutes()
                : 35;

        LocalDateTime etaTime = isScheduled
                ? request.getScheduledDeliveryTime()
                : LocalDateTime.now().plusMinutes(initialEtaMinutes);

        String trackingNumber = "GK-DLV-"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-"
                + UUID.randomUUID().toString().substring(0, 5).toUpperCase();

        HomeDelivery delivery = HomeDelivery.builder()
                .trackingNumber(trackingNumber)
                .orderOnlineId(request.getOrderOnlineId())
                .customerId(request.getCustomerId())
                .addressId(address.getId())
                .fullDeliveryAddress(formatFullAddress(address))
                .pincode(address.getPincode())
                .destinationLatitude(address.getLatitude())
                .destinationLongitude(address.getLongitude())
                .deliveryZoneId(radiusCheck.getMatchedZoneId())
                .deliveryZoneName(charges.getZoneName())
                .distanceKm(radiusCheck.getDistanceKm())
                .orderSubtotal(charges.getOrderSubtotal())
                .deliveryCharge(charges.getBaseDeliveryFee().add(charges.getDistanceSurcharge()))
                .packagingCharge(charges.getPackagingCharge())
                .taxAmount(charges.getCgstAmount().add(charges.getSgstAmount()))
                .totalDeliveryFee(charges.getTotalDeliveryCharges())
                .freeDeliveryApplied(charges.getFreeDeliveryEligible())
                .status(isScheduled ? DeliveryStatus.SCHEDULED : DeliveryStatus.PENDING_ASSIGNMENT)
                .scheduledDelivery(isScheduled)
                .scheduledDeliveryTime(request.getScheduledDeliveryTime())
                .rescheduleCount(0)
                .deliveryInstructions(request.getDeliveryInstructions())
                .contactlessDelivery(Boolean.TRUE.equals(request.getContactlessDelivery()))
                .gatePassCode(request.getGatePassCode())
                .alternatePhone(request.getAlternatePhone())
                .currentDriverLatitude(KITCHEN_LATITUDE)
                .currentDriverLongitude(KITCHEN_LONGITUDE)
                .currentLocationLabel(KITCHEN_HUB_NAME)
                .remainingDistanceKm(radiusCheck.getDistanceKm())
                .estimatedMinutesRemaining(initialEtaMinutes)
                .estimatedArrivalTime(etaTime)
                .build();

        String initialEventTitle = isScheduled ? "Scheduled Delivery Created" : "Delivery Dispatch Created";
        String initialEventDesc = isScheduled
                ? "Home delivery scheduled for " + request.getScheduledDeliveryTime().format(INDIAN_12HR_FORMATTER) + " (" + charges.getZoneName() + ")."
                : "ASAP home delivery created (" + radiusCheck.getDistanceKm() + " km, " + charges.getZoneName() + ") and queued for rider assignment.";

        delivery.addTimelineEvent(DeliveryTimelineEvent.builder()
                .status(delivery.getStatus())
                .eventTitle(initialEventTitle)
                .description(initialEventDesc)
                .actor("SYSTEM")
                .latitude(KITCHEN_LATITUDE)
                .longitude(KITCHEN_LONGITUDE)
                .eventTime(LocalDateTime.now())
                .build());

        HomeDelivery saved = deliveryRepository.save(delivery);
        return mapToHomeDeliveryResponse(saved, initialEventDesc);
    }

    @Override
    @Transactional
    public HomeDeliveryResponse rescheduleDelivery(Long deliveryId, ScheduleDeliveryRequest request) {
        return rescheduleDeliverySlot(deliveryId, request);
    }

    // ==========================================
    // FEATURE #121: DELIVERY INSTRUCTIONS
    // ==========================================
    @Override
    @Transactional
    public HomeDeliveryResponse updateDeliveryInstructions(Long deliveryId, DeliveryInstructionsRequest request) {
        HomeDelivery delivery = findDeliveryById(deliveryId);

        if (delivery.getStatus() == DeliveryStatus.DELIVERED || delivery.getStatus() == DeliveryStatus.CANCELLED) {
            throw new IllegalArgumentException("Cannot update instructions for a " + delivery.getStatus() + " delivery");
        }

        delivery.setDeliveryInstructions(request.getDeliveryInstructions().trim());
        if (request.getContactlessDelivery() != null) {
            delivery.setContactlessDelivery(request.getContactlessDelivery());
        }
        if (request.getGatePassCode() != null) {
            delivery.setGatePassCode(request.getGatePassCode().trim());
        }
        if (request.getAlternatePhone() != null) {
            delivery.setAlternatePhone(request.getAlternatePhone().trim());
        }

        String desc = "Updated rider instructions: \"" + delivery.getDeliveryInstructions() + "\""
                + (Boolean.TRUE.equals(delivery.getContactlessDelivery()) ? " [Contactless Drop-off Enabled]" : "")
                + (delivery.getGatePassCode() != null ? " [Gate Code: " + delivery.getGatePassCode() + "]" : "");

        delivery.addTimelineEvent(DeliveryTimelineEvent.builder()
                .status(delivery.getStatus())
                .eventTitle("Delivery Instructions Updated")
                .description(desc)
                .actor("CUSTOMER")
                .eventTime(LocalDateTime.now())
                .build());

        return mapToHomeDeliveryResponse(deliveryRepository.save(delivery), desc);
    }

    // ==========================================
    // FEATURE #122: DRIVER ASSIGNMENT
    // ==========================================
    @Override
    @Transactional
    public HomeDeliveryResponse assignDriver(Long deliveryId, AssignDriverRequest request) {
        HomeDelivery delivery = findDeliveryById(deliveryId);

        if (delivery.getStatus() == DeliveryStatus.DELIVERED || delivery.getStatus() == DeliveryStatus.CANCELLED) {
            throw new IllegalArgumentException("Cannot assign driver to a " + delivery.getStatus() + " delivery");
        }

        double startLat = request.getStartLatitude() != null ? request.getStartLatitude() : KITCHEN_LATITUDE;
        double startLon = request.getStartLongitude() != null ? request.getStartLongitude() : KITCHEN_LONGITUDE;

        String generatedOtp = String.format("%04d", 1000 + secureRandom.nextInt(9000));

        delivery.setDriverId(request.getDriverId());
        delivery.setDriverName(request.getDriverName().trim());
        delivery.setDriverPhone(request.getDriverPhone().trim());
        delivery.setVehicleNumber(request.getVehicleNumber().trim().toUpperCase());
        delivery.setStatus(DeliveryStatus.DRIVER_ASSIGNED);
        delivery.setAssignedAt(LocalDateTime.now());
        delivery.setCurrentDriverLatitude(startLat);
        delivery.setCurrentDriverLongitude(startLon);
        delivery.setCurrentLocationLabel("Assigned at " + KITCHEN_HUB_NAME);
        delivery.setLastLocationUpdatedAt(LocalDateTime.now());
        delivery.setDeliveryOtp(generatedOtp);
        delivery.setOtpVerified(false);
        delivery.setOtpFailedAttempts(0);

        recalculateEtaFields(delivery);

        String desc = String.format("Rider %s (ID #%d, Vehicle %s, Ph: %s) assigned. Secure 4-digit handover OTP generated.",
                delivery.getDriverName(), delivery.getDriverId(), delivery.getVehicleNumber(), delivery.getDriverPhone());

        delivery.addTimelineEvent(DeliveryTimelineEvent.builder()
                .status(DeliveryStatus.DRIVER_ASSIGNED)
                .eventTitle("Delivery Partner Assigned")
                .description(desc)
                .actor("DISPATCH_MANAGER")
                .latitude(startLat)
                .longitude(startLon)
                .eventTime(LocalDateTime.now())
                .build());

        return mapToHomeDeliveryResponse(deliveryRepository.save(delivery), desc);
    }

    // ==========================================
    // FEATURE #123: LIVE TRACKING & #256 OUT FOR DELIVERY WHATSAPP
    // ==========================================
    @Override
    @Transactional
    public HomeDeliveryResponse updateDriverLocation(Long deliveryId, DriverLocationUpdateRequest request) {
        HomeDelivery delivery = findDeliveryById(deliveryId);

        if (delivery.getDriverId() == null) {
            throw new IllegalArgumentException("Assign a delivery partner before updating live GPS telemetry");
        }

        if (delivery.getStatus() == DeliveryStatus.DELIVERED || delivery.getStatus() == DeliveryStatus.CANCELLED) {
            throw new IllegalArgumentException("Cannot update GPS telemetry for a " + delivery.getStatus() + " delivery");
        }

        delivery.setCurrentDriverLatitude(request.getLatitude());
        delivery.setCurrentDriverLongitude(request.getLongitude());
        delivery.setLastLocationUpdatedAt(LocalDateTime.now());

        if (request.getCurrentLocationLabel() != null && !request.getCurrentLocationLabel().isBlank()) {
            delivery.setCurrentLocationLabel(request.getCurrentLocationLabel().trim());
        } else {
            delivery.setCurrentLocationLabel(String.format("GPS (%.4f, %.4f)", request.getLatitude(), request.getLongitude()));
        }

        DeliveryStatus previousStatus = delivery.getStatus();
        if (request.getTransitStatus() != null) {
            if (request.getTransitStatus() == DeliveryStatus.DELIVERED) {
                throw new IllegalArgumentException("Use the Delivery OTP verification endpoint (/verify-otp) to complete delivery");
            }
            delivery.setStatus(request.getTransitStatus());
            if ((request.getTransitStatus() == DeliveryStatus.PICKED_UP || request.getTransitStatus() == DeliveryStatus.OUT_FOR_DELIVERY)
                    && delivery.getPickedUpAt() == null) {
                delivery.setPickedUpAt(LocalDateTime.now());
            }
        } else if (delivery.getStatus() == DeliveryStatus.DRIVER_ASSIGNED) {
            delivery.setStatus(DeliveryStatus.OUT_FOR_DELIVERY);
            if (delivery.getPickedUpAt() == null) {
                delivery.setPickedUpAt(LocalDateTime.now());
            }
        }

        double speed = (request.getSpeedKmph() != null && request.getSpeedKmph() > 2.0)
                ? request.getSpeedKmph()
                : AVERAGE_CITY_SPEED_KMPH;
        recalculateEtaFieldsWithSpeed(delivery, speed);

        String desc = String.format("Rider at %s — %.2f km remaining (ETA: %d mins).",
                delivery.getCurrentLocationLabel(),
                delivery.getRemainingDistanceKm(),
                delivery.getEstimatedMinutesRemaining());

        if (previousStatus != delivery.getStatus()) {
            delivery.addTimelineEvent(DeliveryTimelineEvent.builder()
                    .status(delivery.getStatus())
                    .eventTitle("Status Updated: " + delivery.getStatus().name().replace('_', ' '))
                    .description(desc)
                    .actor("RIDER #" + delivery.getDriverId())
                    .latitude(request.getLatitude())
                    .longitude(request.getLongitude())
                    .eventTime(LocalDateTime.now())
                    .build());
        }

        HomeDelivery savedDelivery = deliveryRepository.save(delivery);

        // FEATURE #256 - OUT FOR DELIVERY WHATSAPP NOTIFICATION
        if (previousStatus != DeliveryStatus.OUT_FOR_DELIVERY
                && savedDelivery.getStatus() == DeliveryStatus.OUT_FOR_DELIVERY) {
            sendOutForDeliveryWhatsApp(savedDelivery);
        }

        return mapToHomeDeliveryResponse(savedDelivery, desc);
    }

    // ==========================================
    // FEATURE #256: OUT FOR DELIVERY WHATSAPP HELPER
    // ==========================================
    private void sendOutForDeliveryWhatsApp(HomeDelivery delivery) {
        try {
            userRepository.findById(delivery.getCustomerId()).ifPresent(customer -> {
                String phone = (delivery.getAlternatePhone() != null && !delivery.getAlternatePhone().isBlank())
                        ? delivery.getAlternatePhone().trim()
                        : customer.getMobileNumber();

                if (phone == null || phone.isBlank()) {
                    log.warn("Customer phone missing for Out for Delivery WhatsApp notification, delivery ID: {}",
                            delivery.getId());
                    return;
                }

                String customerName = (customer.getFirstName() != null && !customer.getFirstName().isBlank())
                        ? customer.getFirstName().trim()
                        : "Customer";

                String driverInfo = (delivery.getDriverName() != null && !delivery.getDriverName().isBlank())
                        ? delivery.getDriverName()
                                + (delivery.getVehicleNumber() != null ? " (" + delivery.getVehicleNumber() + ")" : "")
                        : "Delivery Partner";

                String etaText = delivery.getEstimatedMinutesRemaining() != null
                        ? delivery.getEstimatedMinutesRemaining() + " mins"
                        : "shortly";

                String message = "Namaste " + customerName + "!\n\n"
                        + "Your order (" + delivery.getTrackingNumber() + ") is now OUT FOR DELIVERY.\n\n"
                        + "Delivery Partner: " + driverInfo + "\n"
                        + "Estimated Arrival: " + etaText + "\n\n"
                        + "Godavari's Kitchen";

                whatsAppService.sendTextMessage(phone, message);
            });
        } catch (Exception ex) {
            // Notification failure must not roll back live location / status updates
            log.error("Out for Delivery WhatsApp notification failed for home delivery ID: {}",
                    delivery.getId(), ex);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public HomeDeliveryResponse getLiveTracking(Long deliveryId) {
        HomeDelivery delivery = findDeliveryById(deliveryId);
        String msg = String.format("Status: %s | Location: %s | Remaining: %.2f km | ETA: %d mins",
                delivery.getStatus(),
                delivery.getCurrentLocationLabel() != null ? delivery.getCurrentLocationLabel() : KITCHEN_HUB_NAME,
                delivery.getRemainingDistanceKm() != null ? delivery.getRemainingDistanceKm() : delivery.getDistanceKm(),
                delivery.getEstimatedMinutesRemaining() != null ? delivery.getEstimatedMinutesRemaining() : 0);

        return mapToHomeDeliveryResponse(delivery, msg);
    }

    // ==========================================
    // FEATURE #124: ETA
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public DeliveryEtaResponse getDeliveryEta(Long deliveryId) {
        HomeDelivery delivery = findDeliveryById(deliveryId);

        if (delivery.getStatus() == DeliveryStatus.DELIVERED) {
            return DeliveryEtaResponse.builder()
                    .deliveryId(delivery.getId())
                    .trackingNumber(delivery.getTrackingNumber())
                    .currentStatus(DeliveryStatus.DELIVERED)
                    .remainingDistanceKm(0.0)
                    .kitchenPrepBufferMinutes(0)
                    .transitTimeMinutes(0)
                    .trafficBufferMinutes(0)
                    .estimatedMinutesRemaining(0)
                    .estimatedArrivalTime(delivery.getDeliveredAt())
                    .scheduledDeliveryTime(delivery.getScheduledDeliveryTime())
                    .etaSummary("Order has already been delivered.")
                    .build();
        }

        double currentLat = delivery.getCurrentDriverLatitude() != null
                ? delivery.getCurrentDriverLatitude()
                : KITCHEN_LATITUDE;
        double currentLon = delivery.getCurrentDriverLongitude() != null
                ? delivery.getCurrentDriverLongitude()
                : KITCHEN_LONGITUDE;

        double remainingKm = calculateHaversineKm(
                currentLat, currentLon,
                delivery.getDestinationLatitude(), delivery.getDestinationLongitude());

        int prepBuffer = (delivery.getStatus() == DeliveryStatus.PENDING_ASSIGNMENT
                || delivery.getStatus() == DeliveryStatus.SCHEDULED
                || delivery.getStatus() == DeliveryStatus.DRIVER_ASSIGNED) ? 10 : 0;

        int transitMins = (int) Math.ceil((remainingKm / AVERAGE_CITY_SPEED_KMPH) * 60.0);
        int trafficBuffer = remainingKm > 0.3 ? 4 : 1;
        int totalRemainingMins = Math.max(1, prepBuffer + transitMins + trafficBuffer);

        LocalDateTime eta = LocalDateTime.now().plusMinutes(totalRemainingMins);
        if (Boolean.TRUE.equals(delivery.getScheduledDelivery())
                && delivery.getScheduledDeliveryTime() != null
                && delivery.getScheduledDeliveryTime().isAfter(eta)) {
            eta = delivery.getScheduledDeliveryTime();
        }

        String summary = String.format("Arriving in ~%d mins (%.2f km away) by %s.",
                totalRemainingMins,
                remainingKm,
                eta.format(DateTimeFormatter.ofPattern("hh:mm:ss a")));

        return DeliveryEtaResponse.builder()
                .deliveryId(delivery.getId())
                .trackingNumber(delivery.getTrackingNumber())
                .currentStatus(delivery.getStatus())
                .remainingDistanceKm(remainingKm)
                .kitchenPrepBufferMinutes(prepBuffer)
                .transitTimeMinutes(transitMins)
                .trafficBufferMinutes(trafficBuffer)
                .estimatedMinutesRemaining(totalRemainingMins)
                .estimatedArrivalTime(eta)
                .scheduledDeliveryTime(delivery.getScheduledDeliveryTime())
                .etaSummary(summary)
                .build();
    }

    // ==========================================
    // FEATURE #125: DELIVERY TIMELINE
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public List<DeliveryTimelineEventResponse> getDeliveryTimeline(Long deliveryId) {
        if (!deliveryRepository.existsById(deliveryId)) {
            throw new ResourceNotFoundException("Home delivery not found with ID: " + deliveryId);
        }

        return timelineRepository.findByDeliveryIdOrderByEventTimeAsc(deliveryId)
                .stream()
                .map(this::mapToTimelineEventResponse)
                .collect(Collectors.toList());
    }

    // ==========================================
    // FEATURE #126: DELIVERY OTP
    // ==========================================
    @Override
    @Transactional
    public HomeDeliveryResponse verifyDeliveryOtp(Long deliveryId, VerifyDeliveryOtpRequest request) {
        HomeDelivery delivery = findDeliveryById(deliveryId);

        if (delivery.getStatus() == DeliveryStatus.DELIVERED) {
            throw new IllegalArgumentException("Delivery is already marked as DELIVERED");
        }

        if (delivery.getStatus() == DeliveryStatus.CANCELLED) {
            throw new IllegalArgumentException("Cannot verify OTP for a CANCELLED delivery");
        }

        if (delivery.getDriverId() == null || delivery.getDeliveryOtp() == null) {
            throw new IllegalArgumentException("No rider/OTP has been assigned to this delivery yet");
        }

        if (delivery.getOtpFailedAttempts() >= 5) {
            throw new IllegalArgumentException("Maximum OTP verification attempts exceeded. Regenerate a fresh Delivery OTP.");
        }

        if (!delivery.getDeliveryOtp().equals(request.getOtp().trim())) {
            delivery.setOtpFailedAttempts(delivery.getOtpFailedAttempts() + 1);
            deliveryRepository.save(delivery);
            int attemptsLeft = Math.max(0, 5 - delivery.getOtpFailedAttempts());
            throw new IllegalArgumentException("Invalid Delivery OTP. Verification failed (" + attemptsLeft + " attempts remaining).");
        }

        LocalDateTime now = LocalDateTime.now();
        delivery.setOtpVerified(true);
        delivery.setStatus(DeliveryStatus.DELIVERED);
        delivery.setDeliveredAt(now);
        delivery.setCurrentDriverLatitude(delivery.getDestinationLatitude());
        delivery.setCurrentDriverLongitude(delivery.getDestinationLongitude());
        delivery.setCurrentLocationLabel("Delivered at Customer Doorstep (" + delivery.getPincode() + ")");
        delivery.setRemainingDistanceKm(0.0);
        delivery.setEstimatedMinutesRemaining(0);
        delivery.setEstimatedArrivalTime(now);
        delivery.setLastLocationUpdatedAt(now);

        if (delivery.getOrderOnlineId() != null) {
            orderOnlineRepository.findById(delivery.getOrderOnlineId()).ifPresent(order -> {
                order.setStatus(OrderOnlineStatus.DELIVERED);
                orderOnlineRepository.save(order);
            });
        }

        String handoverNote = (request.getHandoverNote() != null && !request.getHandoverNote().isBlank())
                ? " Handover note: " + request.getHandoverNote().trim()
                : "";

        String desc = "Customer 4-digit Delivery OTP verified. Order successfully delivered by "
                + delivery.getDriverName() + "." + handoverNote;

        delivery.addTimelineEvent(DeliveryTimelineEvent.builder()
                .status(DeliveryStatus.DELIVERED)
                .eventTitle("Delivered & OTP Verified")
                .description(desc)
                .actor("RIDER #" + delivery.getDriverId())
                .latitude(delivery.getDestinationLatitude())
                .longitude(delivery.getDestinationLongitude())
                .eventTime(now)
                .build());

        HomeDelivery savedDelivery = deliveryRepository.save(delivery);

        // FEATURE #257 - DELIVERED WHATSAPP NOTIFICATION
        sendHomeDeliveryDeliveredWhatsApp(savedDelivery);

        return mapToHomeDeliveryResponse(savedDelivery, desc);
    }

    // ==========================================
    // FEATURE #257: DELIVERED WHATSAPP HELPER
    // ==========================================
    private void sendHomeDeliveryDeliveredWhatsApp(HomeDelivery delivery) {
        try {
            userRepository.findById(delivery.getCustomerId()).ifPresent(customer -> {
                String phone = (delivery.getAlternatePhone() != null && !delivery.getAlternatePhone().isBlank())
                        ? delivery.getAlternatePhone().trim()
                        : customer.getMobileNumber();

                if (phone == null || phone.isBlank()) {
                    log.warn("Customer phone missing for Delivered WhatsApp notification, delivery ID: {}",
                            delivery.getId());
                    return;
                }

                String customerName = (customer.getFirstName() != null && !customer.getFirstName().isBlank())
                        ? customer.getFirstName().trim()
                        : "Customer";

                String deliveredTime = delivery.getDeliveredAt() != null
                        ? delivery.getDeliveredAt().format(INDIAN_12HR_FORMATTER)
                        : LocalDateTime.now().format(INDIAN_12HR_FORMATTER);

                String message = "Namaste " + customerName + "!\n\n"
                        + "Your order (" + delivery.getTrackingNumber() + ") has been DELIVERED.\n\n"
                        + "Delivered By: " + (delivery.getDriverName() != null ? delivery.getDriverName() : "Delivery Partner") + "\n"
                        + "Delivered At: " + deliveredTime + "\n\n"
                        + "Thank you for ordering from Godavari's Kitchen! Enjoy your meal.";

                whatsAppService.sendTextMessage(phone, message);
            });
        } catch (Exception ex) {
            // Notification failure must not roll back OTP delivery confirmation
            log.error("Delivered WhatsApp notification failed for home delivery ID: {}",
                    delivery.getId(), ex);
        }
    }

    @Override
    @Transactional
    public HomeDeliveryResponse regenerateDeliveryOtp(Long deliveryId) {
        HomeDelivery delivery = findDeliveryById(deliveryId);

        if (delivery.getStatus() == DeliveryStatus.DELIVERED || delivery.getStatus() == DeliveryStatus.CANCELLED) {
            throw new IllegalArgumentException("Cannot regenerate OTP for a " + delivery.getStatus() + " delivery");
        }

        if (delivery.getDriverId() == null) {
            throw new IllegalArgumentException("Assign a delivery partner before generating a Delivery OTP");
        }

        String freshOtp = String.format("%04d", 1000 + secureRandom.nextInt(9000));
        delivery.setDeliveryOtp(freshOtp);
        delivery.setOtpVerified(false);
        delivery.setOtpFailedAttempts(0);

        String desc = "New 4-digit customer handover OTP generated (" + freshOtp + ") and failed attempt counter reset.";

        delivery.addTimelineEvent(DeliveryTimelineEvent.builder()
                .status(delivery.getStatus())
                .eventTitle("Delivery OTP Regenerated")
                .description(desc)
                .actor("SYSTEM")
                .eventTime(LocalDateTime.now())
                .build());

        return mapToHomeDeliveryResponse(deliveryRepository.save(delivery), desc);
    }

    // ==========================================
    // FEATURE #127: DELIVERED STATUS
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public DeliveredStatusResponse getDeliveredStatus(Long deliveryId) {
        HomeDelivery delivery = findDeliveryById(deliveryId);
        boolean isDelivered = delivery.getStatus() == DeliveryStatus.DELIVERED;

        String slaStatus;
        if (!isDelivered) {
            slaStatus = "IN_PROGRESS (" + delivery.getStatus() + ")";
        } else if (delivery.getScheduledDeliveryTime() != null && delivery.getDeliveredAt() != null) {
            slaStatus = !delivery.getDeliveredAt().isAfter(delivery.getScheduledDeliveryTime().plusMinutes(10))
                    ? "ON_TIME_SLA_MET"
                    : "DELAYED_BEYOND_SLOT";
        } else {
            slaStatus = "COMPLETED_ASAP";
        }

        String summary = isDelivered
                ? String.format("Delivered on %s by %s (%s) — OTP Verified.",
                        delivery.getDeliveredAt().format(INDIAN_12HR_FORMATTER),
                        delivery.getDriverName() != null ? delivery.getDriverName() : "Delivery Partner",
                        delivery.getVehicleNumber() != null ? delivery.getVehicleNumber() : "N/A")
                : String.format("Delivery is currently in %s status (not yet delivered).", delivery.getStatus());

        return DeliveredStatusResponse.builder()
                .deliveryId(delivery.getId())
                .trackingNumber(delivery.getTrackingNumber())
                .customerId(delivery.getCustomerId())
                .status(delivery.getStatus())
                .delivered(isDelivered)
                .otpVerified(delivery.getOtpVerified())
                .fullDeliveryAddress(delivery.getFullDeliveryAddress())
                .deliveryZoneName(delivery.getDeliveryZoneName())
                .distanceKm(delivery.getDistanceKm())
                .orderSubtotal(delivery.getOrderSubtotal())
                .totalDeliveryFee(delivery.getTotalDeliveryFee())
                .driverId(delivery.getDriverId())
                .driverName(delivery.getDriverName())
                .vehicleNumber(delivery.getVehicleNumber())
                .slaStatus(slaStatus)
                .scheduledDeliveryTime(delivery.getScheduledDeliveryTime())
                .deliveredAt(delivery.getDeliveredAt())
                .statusSummary(summary)
                .build();
    }

    // ==========================================
    // FEATURE #128: DELIVERY HISTORY
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public List<HomeDeliveryResponse> getCustomerDeliveryHistory(Long customerId, DeliveryStatus status) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("Valid Customer ID is required");
        }

        List<HomeDelivery> records = (status != null)
                ? deliveryRepository.findByCustomerIdAndStatusOrderByCreatedAtDesc(customerId, status)
                : deliveryRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);

        return records.stream()
                .map(d -> mapToHomeDeliveryResponse(d,
                        "Historical record — Status: " + d.getStatus() + " | Total: ₹" + d.getOrderSubtotal().add(d.getTotalDeliveryFee())))
                .collect(Collectors.toList());
    }

    // ==========================================
    // FEATURE #129: CANCEL ORDER
    // ==========================================
    @Override
    @Transactional
    public HomeDeliveryResponse cancelDelivery(Long deliveryId, CancelDeliveryRequest request) {
        HomeDelivery delivery = findDeliveryById(deliveryId);

        if (delivery.getStatus() == DeliveryStatus.DELIVERED) {
            throw new IllegalArgumentException("Cannot cancel an order that has already been DELIVERED");
        }

        if (delivery.getStatus() == DeliveryStatus.CANCELLED) {
            throw new IllegalArgumentException("Delivery is already CANCELLED");
        }

        BigDecimal totalPaid = delivery.getOrderSubtotal().add(delivery.getTotalDeliveryFee());
        boolean riderInTransit = delivery.getStatus() == DeliveryStatus.PICKED_UP
                || delivery.getStatus() == DeliveryStatus.OUT_FOR_DELIVERY;

        // Full refund before dispatch; deduct delivery logistics fee if rider already picked up
        BigDecimal refund = riderInTransit
                ? delivery.getOrderSubtotal().setScale(2, RoundingMode.HALF_UP)
                : totalPaid.setScale(2, RoundingMode.HALF_UP);

        String actor = (request.getCancelledBy() != null && !request.getCancelledBy().isBlank())
                ? request.getCancelledBy().trim().toUpperCase()
                : "CUSTOMER";

        LocalDateTime now = LocalDateTime.now();
        delivery.setStatus(DeliveryStatus.CANCELLED);
        delivery.setCancelledAt(now);
        delivery.setCancellationReason(request.getCancellationReason().trim());
        delivery.setCancelledBy(actor);
        delivery.setRefundAmount(refund);
        delivery.setEstimatedMinutesRemaining(0);

        if (delivery.getOrderOnlineId() != null) {
            orderOnlineRepository.findById(delivery.getOrderOnlineId()).ifPresent(order -> {
                order.setStatus(OrderOnlineStatus.CANCELLED);
                orderOnlineRepository.save(order);
            });
        }

        String desc = String.format("Delivery cancelled by %s. Reason: \"%s\". Eligible refund: ₹%.2f.",
                actor, delivery.getCancellationReason(), refund);

        delivery.addTimelineEvent(DeliveryTimelineEvent.builder()
                .status(DeliveryStatus.CANCELLED)
                .eventTitle("Delivery Order Cancelled")
                .description(desc)
                .actor(actor)
                .eventTime(now)
                .build());

        return mapToHomeDeliveryResponse(deliveryRepository.save(delivery), desc);
    }

    // ==========================================
    // FEATURE #130: RESCHEDULE DELIVERY
    // ==========================================
    @Override
    @Transactional
    public HomeDeliveryResponse rescheduleDeliverySlot(Long deliveryId, ScheduleDeliveryRequest request) {
        HomeDelivery delivery = findDeliveryById(deliveryId);

        if (delivery.getStatus() == DeliveryStatus.DELIVERED || delivery.getStatus() == DeliveryStatus.CANCELLED) {
            throw new IllegalArgumentException("Cannot reschedule a delivery that is already " + delivery.getStatus());
        }

        if (delivery.getStatus() == DeliveryStatus.OUT_FOR_DELIVERY) {
            throw new IllegalArgumentException("Cannot reschedule an order that is already OUT_FOR_DELIVERY");
        }

        if (request.getScheduledDeliveryTime().isBefore(LocalDateTime.now().plusMinutes(30))) {
            throw new IllegalArgumentException("New scheduled delivery time must be at least 30 minutes in the future");
        }

        delivery.setScheduledDelivery(true);
        delivery.setScheduledDeliveryTime(request.getScheduledDeliveryTime());
        delivery.setEstimatedArrivalTime(request.getScheduledDeliveryTime());
        delivery.setRescheduleCount((delivery.getRescheduleCount() != null ? delivery.getRescheduleCount() : 0) + 1);

        if (delivery.getDriverId() == null) {
            delivery.setStatus(DeliveryStatus.SCHEDULED);
        }

        String formattedTime = request.getScheduledDeliveryTime().format(INDIAN_12HR_FORMATTER);
        String noteSuffix = (request.getScheduleNote() != null && !request.getScheduleNote().isBlank())
                ? " Note: " + request.getScheduleNote().trim()
                : "";

        String desc = String.format("Delivery rescheduled (attempt #%d) to new slot: %s.%s",
                delivery.getRescheduleCount(), formattedTime, noteSuffix);

        delivery.addTimelineEvent(DeliveryTimelineEvent.builder()
                .status(delivery.getStatus())
                .eventTitle("Delivery Rescheduled (#" + delivery.getRescheduleCount() + ")")
                .description(desc)
                .actor("CUSTOMER / DISPATCH")
                .eventTime(LocalDateTime.now())
                .build());

        return mapToHomeDeliveryResponse(deliveryRepository.save(delivery), desc);
    }

    // ==========================================
    // FEATURE #131: CUSTOMER FEEDBACK
    // ==========================================
    @Override
    @Transactional
    public DeliveryFeedbackResponse submitDeliveryFeedback(Long deliveryId, DeliveryFeedbackRequest request) {
        HomeDelivery delivery = findDeliveryById(deliveryId);

        if (delivery.getStatus() != DeliveryStatus.DELIVERED) {
            throw new IllegalArgumentException("Feedback can only be submitted after the order is DELIVERED (current status: " + delivery.getStatus() + ")");
        }

        if (feedbackRepository.existsByDeliveryId(deliveryId)) {
            throw new IllegalArgumentException("Feedback has already been submitted for Delivery ID: " + deliveryId);
        }

        DeliveryFeedback feedback = DeliveryFeedback.builder()
                .deliveryId(delivery.getId())
                .customerId(delivery.getCustomerId())
                .driverId(delivery.getDriverId())
                .overallRating(request.getOverallRating())
                .foodQualityRating(request.getFoodQualityRating())
                .deliveryPartnerRating(request.getDeliveryPartnerRating())
                .packagingRating(request.getPackagingRating() != null ? request.getPackagingRating() : request.getOverallRating())
                .quickTags(request.getQuickTags() != null ? request.getQuickTags().trim() : null)
                .comments(request.getComments() != null ? request.getComments().trim() : null)
                .recommendToFriends(request.getRecommendToFriends() != null ? request.getRecommendToFriends() : true)
                .build();

        DeliveryFeedback saved = feedbackRepository.save(feedback);

        delivery.setFeedbackSubmitted(true);
        delivery.addTimelineEvent(DeliveryTimelineEvent.builder()
                .status(DeliveryStatus.DELIVERED)
                .eventTitle("Customer Feedback Submitted")
                .description(String.format("Customer rated Overall: %d/5, Food: %d/5, Rider: %d/5.",
                        saved.getOverallRating(), saved.getFoodQualityRating(), saved.getDeliveryPartnerRating()))
                .actor("CUSTOMER")
                .eventTime(LocalDateTime.now())
                .build());
        deliveryRepository.save(delivery);

        return mapToFeedbackResponse(saved, delivery);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryFeedbackResponse getDeliveryFeedback(Long deliveryId) {
        HomeDelivery delivery = findDeliveryById(deliveryId);
        DeliveryFeedback feedback = feedbackRepository.findByDeliveryId(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("No feedback found for Delivery ID: " + deliveryId));

        return mapToFeedbackResponse(feedback, delivery);
    }

    // ==========================================
    // FEATURE #132: REORDER
    // ==========================================
    @Override
    @Transactional
    public HomeDeliveryResponse reorderDelivery(Long deliveryId, ReorderDeliveryRequest request) {
        HomeDelivery previous = findDeliveryById(deliveryId);

        Long targetAddressId = (request != null && request.getOverrideAddressId() != null)
                ? request.getOverrideAddressId()
                : previous.getAddressId();

        String instructions = (request != null && request.getDeliveryInstructions() != null && !request.getDeliveryInstructions().isBlank())
                ? request.getDeliveryInstructions().trim()
                : previous.getDeliveryInstructions();

        Boolean contactless = (request != null && request.getContactlessDelivery() != null)
                ? request.getContactlessDelivery()
                : previous.getContactlessDelivery();

        LocalDateTime scheduledTime = (request != null) ? request.getScheduledDeliveryTime() : null;

        DeliveryDispatchRequest dispatchRequest = DeliveryDispatchRequest.builder()
                .customerId(previous.getCustomerId())
                .addressId(targetAddressId)
                .orderSubtotal(previous.getOrderSubtotal())
                .scheduledDeliveryTime(scheduledTime)
                .deliveryInstructions(instructions)
                .contactlessDelivery(contactless)
                .gatePassCode(previous.getGatePassCode())
                .alternatePhone(previous.getAlternatePhone())
                .build();

        HomeDeliveryResponse newDispatch = createAndScheduleDelivery(dispatchRequest);

        HomeDelivery createdEntity = findDeliveryById(newDispatch.getId());
        String reorderNote = "Reordered from previous tracking #" + previous.getTrackingNumber() + " (Delivery ID #" + previous.getId() + ").";
        createdEntity.addTimelineEvent(DeliveryTimelineEvent.builder()
                .status(createdEntity.getStatus())
                .eventTitle("Repeat Order Dispatched")
                .description(reorderNote)
                .actor("CUSTOMER")
                .eventTime(LocalDateTime.now())
                .build());

        return mapToHomeDeliveryResponse(deliveryRepository.save(createdEntity), reorderNote);
    }

    // ==========================================
    // FEATURE #133: DELIVERY CONFIRMATION
    // ==========================================
    @Override
    @Transactional
    public DeliveryConfirmationResponse confirmDeliveryReceipt(Long deliveryId, DeliveryConfirmationRequest request) {
        HomeDelivery delivery = findDeliveryById(deliveryId);

        if (delivery.getStatus() != DeliveryStatus.DELIVERED) {
            throw new IllegalArgumentException("Delivery confirmation is only available once status is DELIVERED (current: " + delivery.getStatus() + ")");
        }

        LocalDateTime now = LocalDateTime.now();
        if (delivery.getProofOfDeliveryCode() == null) {
            String podCode = "POD-"
                    + now.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                    + "-"
                    + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            delivery.setProofOfDeliveryCode(podCode);
        }

        delivery.setCustomerConfirmedReceipt(true);
        delivery.setCustomerConfirmedAt(now);
        if (request != null && request.getDoorstepPhotoUrl() != null && !request.getDoorstepPhotoUrl().isBlank()) {
            delivery.setDoorstepPhotoUrl(request.getDoorstepPhotoUrl().trim());
        }

        String noteText = (request != null && request.getConfirmationNote() != null && !request.getConfirmationNote().isBlank())
                ? " Note: " + request.getConfirmationNote().trim()
                : "";

        String desc = "Customer officially acknowledged receipt & generated Proof of Delivery (" + delivery.getProofOfDeliveryCode() + ")." + noteText;

        delivery.addTimelineEvent(DeliveryTimelineEvent.builder()
                .status(DeliveryStatus.DELIVERED)
                .eventTitle("Customer Receipt Confirmed (POD)")
                .description(desc)
                .actor("CUSTOMER")
                .eventTime(now)
                .build());

        HomeDelivery saved = deliveryRepository.save(delivery);
        return mapToConfirmationResponse(saved, desc);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryConfirmationResponse getDeliveryConfirmation(Long deliveryId) {
        HomeDelivery delivery = findDeliveryById(deliveryId);

        if (delivery.getStatus() != DeliveryStatus.DELIVERED) {
            throw new IllegalArgumentException("Proof of Delivery is not available until the order is DELIVERED");
        }

        String msg = Boolean.TRUE.equals(delivery.getCustomerConfirmedReceipt())
                ? "Customer receipt confirmed with Proof of Delivery code " + delivery.getProofOfDeliveryCode()
                : "Order delivered via OTP verification; awaiting customer digital receipt acknowledgement.";

        return mapToConfirmationResponse(delivery, msg);
    }

    // ==========================================
    // INTERNAL HELPER METHODS
    // ==========================================
    private HomeDelivery findDeliveryById(Long deliveryId) {
        return deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Home delivery not found with ID: " + deliveryId));
    }

    private DeliveryZone resolveDeliveryZone(double distanceKm, String pincode, List<DeliveryZone> activeZones) {
        if (pincode != null && !pincode.isBlank()) {
            String cleanPin = pincode.trim();
            for (DeliveryZone zone : activeZones) {
                boolean pinMatches = Arrays.stream(zone.getCoveredPincodes().split(","))
                        .map(String::trim)
                        .anyMatch(p -> p.equals(cleanPin));
                if (pinMatches && distanceKm <= zone.getMaxDistanceKm()) {
                    return zone;
                }
            }
        }

        return activeZones.stream()
                .filter(z -> distanceKm >= z.getMinDistanceKm() && distanceKm <= z.getMaxDistanceKm())
                .findFirst()
                .orElse(null);
    }

    private void recalculateEtaFields(HomeDelivery delivery) {
        recalculateEtaFieldsWithSpeed(delivery, AVERAGE_CITY_SPEED_KMPH);
    }

    private void recalculateEtaFieldsWithSpeed(HomeDelivery delivery, double speedKmph) {
        double currentLat = delivery.getCurrentDriverLatitude() != null
                ? delivery.getCurrentDriverLatitude()
                : KITCHEN_LATITUDE;
        double currentLon = delivery.getCurrentDriverLongitude() != null
                ? delivery.getCurrentDriverLongitude()
                : KITCHEN_LONGITUDE;

        double remainingKm = calculateHaversineKm(
                currentLat, currentLon,
                delivery.getDestinationLatitude(), delivery.getDestinationLongitude());

        int prepBuffer = (delivery.getStatus() == DeliveryStatus.DRIVER_ASSIGNED
                || delivery.getStatus() == DeliveryStatus.PENDING_ASSIGNMENT) ? 8 : 0;
        int transitMins = (int) Math.ceil((remainingKm / speedKmph) * 60.0);
        int trafficBuffer = remainingKm > 0.3 ? 3 : 1;
        int totalMins = Math.max(1, prepBuffer + transitMins + trafficBuffer);

        delivery.setRemainingDistanceKm(remainingKm);
        delivery.setEstimatedMinutesRemaining(totalMins);
        delivery.setEstimatedArrivalTime(LocalDateTime.now().plusMinutes(totalMins));
    }

    private double calculateHaversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double earthRadiusKm = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double rawKm = earthRadiusKm * c;
        return BigDecimal.valueOf(rawKm).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private String formatFullAddress(CustomerDeliveryAddress address) {
        StringBuilder sb = new StringBuilder();
        sb.append(address.getFlatOrHouseNo()).append(", ").append(address.getStreetAddress());
        if (address.getLandmark() != null && !address.getLandmark().isBlank()) {
            sb.append(" (Near ").append(address.getLandmark()).append(")");
        }
        sb.append(", ").append(address.getArea())
          .append(", ").append(address.getCity())
          .append(" - ").append(address.getPincode());
        return sb.toString();
    }

    private DeliveryAddressResponse mapToAddressResponse(CustomerDeliveryAddress address) {
        double distanceKm = calculateHaversineKm(
                KITCHEN_LATITUDE, KITCHEN_LONGITUDE,
                address.getLatitude(), address.getLongitude());

        double maxRadius = zoneRepository.findByActiveTrueOrderByMinDistanceKmAsc().stream()
                .mapToDouble(DeliveryZone::getMaxDistanceKm)
                .max()
                .orElse(DEFAULT_MAX_RADIUS_KM);

        return DeliveryAddressResponse.builder()
                .id(address.getId())
                .customerId(address.getCustomerId())
                .label(address.getLabel())
                .recipientName(address.getRecipientName())
                .contactPhone(address.getContactPhone())
                .flatOrHouseNo(address.getFlatOrHouseNo())
                .streetAddress(address.getStreetAddress())
                .landmark(address.getLandmark())
                .area(address.getArea())
                .city(address.getCity())
                .pincode(address.getPincode())
                .latitude(address.getLatitude())
                .longitude(address.getLongitude())
                .formattedAddress(formatFullAddress(address))
                .defaultAddress(address.getDefaultAddress())
                .distanceFromRestaurantKm(distanceKm)
                .serviceable(distanceKm <= maxRadius)
                .createdAt(address.getCreatedAt())
                .updatedAt(address.getUpdatedAt())
                .build();
    }

    private DeliveryZoneResponse mapToZoneResponse(DeliveryZone zone) {
        return DeliveryZoneResponse.builder()
                .id(zone.getId())
                .zoneCode(zone.getZoneCode())
                .zoneName(zone.getZoneName())
                .coveredPincodes(zone.getCoveredPincodes())
                .minDistanceKm(zone.getMinDistanceKm())
                .maxDistanceKm(zone.getMaxDistanceKm())
                .minOrderAmount(zone.getMinOrderAmount())
                .baseDeliveryFee(zone.getBaseDeliveryFee())
                .perKmCharge(zone.getPerKmCharge())
                .freeDeliveryAboveAmount(zone.getFreeDeliveryAboveAmount())
                .estimatedMinutes(zone.getEstimatedMinutes())
                .active(zone.getActive())
                .createdAt(zone.getCreatedAt())
                .updatedAt(zone.getUpdatedAt())
                .build();
    }

    private DeliveryTimelineEventResponse mapToTimelineEventResponse(DeliveryTimelineEvent event) {
        return DeliveryTimelineEventResponse.builder()
                .id(event.getId())
                .status(event.getStatus())
                .eventTitle(event.getEventTitle())
                .description(event.getDescription())
                .actor(event.getActor())
                .latitude(event.getLatitude())
                .longitude(event.getLongitude())
                .eventTime(event.getEventTime())
                .build();
    }

    private DeliveryFeedbackResponse mapToFeedbackResponse(DeliveryFeedback feedback, HomeDelivery delivery) {
        return DeliveryFeedbackResponse.builder()
                .id(feedback.getId())
                .deliveryId(feedback.getDeliveryId())
                .trackingNumber(delivery.getTrackingNumber())
                .customerId(feedback.getCustomerId())
                .driverId(feedback.getDriverId())
                .driverName(delivery.getDriverName())
                .overallRating(feedback.getOverallRating())
                .foodQualityRating(feedback.getFoodQualityRating())
                .deliveryPartnerRating(feedback.getDeliveryPartnerRating())
                .packagingRating(feedback.getPackagingRating())
                .quickTags(feedback.getQuickTags())
                .comments(feedback.getComments())
                .recommendToFriends(feedback.getRecommendToFriends())
                .submittedAt(feedback.getSubmittedAt())
                .build();
    }

    private DeliveryConfirmationResponse mapToConfirmationResponse(HomeDelivery delivery, String message) {
        return DeliveryConfirmationResponse.builder()
                .deliveryId(delivery.getId())
                .trackingNumber(delivery.getTrackingNumber())
                .proofOfDeliveryCode(delivery.getProofOfDeliveryCode())
                .customerId(delivery.getCustomerId())
                .status(delivery.getStatus())
                .otpVerified(delivery.getOtpVerified())
                .customerConfirmedReceipt(delivery.getCustomerConfirmedReceipt())
                .fullDeliveryAddress(delivery.getFullDeliveryAddress())
                .deliveredByDriver(delivery.getDriverName())
                .vehicleNumber(delivery.getVehicleNumber())
                .orderSubtotal(delivery.getOrderSubtotal())
                .totalDeliveryFee(delivery.getTotalDeliveryFee())
                .grandTotalPaid(delivery.getOrderSubtotal().add(delivery.getTotalDeliveryFee()).setScale(2, RoundingMode.HALF_UP))
                .doorstepPhotoUrl(delivery.getDoorstepPhotoUrl())
                .deliveredAt(delivery.getDeliveredAt())
                .customerConfirmedAt(delivery.getCustomerConfirmedAt())
                .confirmationMessage(message)
                .build();
    }

    private HomeDeliveryResponse mapToHomeDeliveryResponse(HomeDelivery delivery, String statusMessage) {
        List<DeliveryTimelineEventResponse> timeline = delivery.getTimelineEvents() != null
                ? delivery.getTimelineEvents().stream()
                        .map(this::mapToTimelineEventResponse)
                        .collect(Collectors.toList())
                : List.of();

        return HomeDeliveryResponse.builder()
                .id(delivery.getId())
                .trackingNumber(delivery.getTrackingNumber())
                .orderOnlineId(delivery.getOrderOnlineId())
                .customerId(delivery.getCustomerId())
                .addressId(delivery.getAddressId())
                .fullDeliveryAddress(delivery.getFullDeliveryAddress())
                .pincode(delivery.getPincode())
                .destinationLatitude(delivery.getDestinationLatitude())
                .destinationLongitude(delivery.getDestinationLongitude())
                .deliveryZoneId(delivery.getDeliveryZoneId())
                .deliveryZoneName(delivery.getDeliveryZoneName())
                .distanceKm(delivery.getDistanceKm())
                .orderSubtotal(delivery.getOrderSubtotal())
                .deliveryCharge(delivery.getDeliveryCharge())
                .packagingCharge(delivery.getPackagingCharge())
                .taxAmount(delivery.getTaxAmount())
                .totalDeliveryFee(delivery.getTotalDeliveryFee())
                .freeDeliveryApplied(delivery.getFreeDeliveryApplied())
                .status(delivery.getStatus())
                .scheduledDelivery(delivery.getScheduledDelivery())
                .scheduledDeliveryTime(delivery.getScheduledDeliveryTime())
                .deliveryInstructions(delivery.getDeliveryInstructions())
                .contactlessDelivery(delivery.getContactlessDelivery())
                .gatePassCode(delivery.getGatePassCode())
                .alternatePhone(delivery.getAlternatePhone())
                .driverId(delivery.getDriverId())
                .driverName(delivery.getDriverName())
                .driverPhone(delivery.getDriverPhone())
                .vehicleNumber(delivery.getVehicleNumber())
                .currentDriverLatitude(delivery.getCurrentDriverLatitude())
                .currentDriverLongitude(delivery.getCurrentDriverLongitude())
                .currentLocationLabel(delivery.getCurrentLocationLabel())
                .remainingDistanceKm(delivery.getRemainingDistanceKm())
                .estimatedMinutesRemaining(delivery.getEstimatedMinutesRemaining())
                .estimatedArrivalTime(delivery.getEstimatedArrivalTime())
                .lastLocationUpdatedAt(delivery.getLastLocationUpdatedAt())
                .deliveryOtp(delivery.getDeliveryOtp())
                .otpVerified(delivery.getOtpVerified())
                .statusMessage(statusMessage)
                .assignedAt(delivery.getAssignedAt())
                .pickedUpAt(delivery.getPickedUpAt())
                .deliveredAt(delivery.getDeliveredAt())
                .timeline(timeline)
                .createdAt(delivery.getCreatedAt())
                .updatedAt(delivery.getUpdatedAt())
                .build();
    }
}