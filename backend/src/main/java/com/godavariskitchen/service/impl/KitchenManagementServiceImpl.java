package com.godavariskitchen.service.impl;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.godavariskitchen.dto.request.AcceptKitchenOrderRequest;
import com.godavariskitchen.dto.request.CreateKitchenTicketRequest;
import com.godavariskitchen.dto.request.KitchenEtaRequest;
import com.godavariskitchen.dto.request.KitchenNoteRequest;
import com.godavariskitchen.dto.request.KitchenPriorityRequest;
import com.godavariskitchen.dto.request.KitchenStatusActionRequest;
import com.godavariskitchen.dto.request.QueueManagementRequest;
import com.godavariskitchen.dto.response.KitchenDailySummaryResponse;
import com.godavariskitchen.dto.response.KitchenDashboardResponse;
import com.godavariskitchen.dto.response.KitchenPerformanceResponse;
import com.godavariskitchen.dto.response.KitchenQueueOverviewResponse;
import com.godavariskitchen.dto.response.KitchenTicketResponse;
import com.godavariskitchen.dto.response.KitchenTimelineEventResponse;
import com.godavariskitchen.entity.KitchenOrderTimeline;
import com.godavariskitchen.entity.KitchenQueueConfig;
import com.godavariskitchen.entity.KitchenTicket;
import com.godavariskitchen.enums.KitchenOrderStatus;
import com.godavariskitchen.enums.KitchenPriority;
import com.godavariskitchen.enums.KitchenStation;
import com.godavariskitchen.repository.KitchenOrderTimelineRepository;
import com.godavariskitchen.repository.KitchenQueueConfigRepository;
import com.godavariskitchen.repository.KitchenTicketRepository;
import com.godavariskitchen.service.KitchenManagementService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import com.godavariskitchen.entity.Order;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.util.CheckoutFulfillmentGuard;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class KitchenManagementServiceImpl implements KitchenManagementService {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter IST_DATE_TIME_FMT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm:ss a", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter KOT_DATE_FMT =
            DateTimeFormatter.ofPattern("yyyyMMdd", Locale.ENGLISH);

    private static final Set<KitchenOrderStatus> ACTIVE_STATUSES = EnumSet.of(
            KitchenOrderStatus.NEW,
            KitchenOrderStatus.ACCEPTED,
            KitchenOrderStatus.PREPARING,
            KitchenOrderStatus.READY,
            KitchenOrderStatus.PACKED
    );

    private static final Set<KitchenOrderStatus> COMPLETED_STATUSES = EnumSet.of(
            KitchenOrderStatus.SERVED
    );

    private final KitchenTicketRepository ticketRepository;
    private final KitchenOrderTimelineRepository timelineRepository;
    private final KitchenQueueConfigRepository queueConfigRepository;

    @PersistenceContext
    private EntityManager entityManager;

    // WhatsApp Cloud API configuration (shared with payment notifications)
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
        return dateTime == null ? null : dateTime.format(IST_DATE_TIME_FMT);
    }

    private boolean isDineInOrder(KitchenTicket ticket) {
        if (ticket.getOrderType() == null) {
            return false;
        }
        String typeName = ticket.getOrderType().name();
        return typeName.contains("DINE") || typeName.contains("TABLE");
    }

    private KitchenQueueConfig getOrCreateQueueConfig() {
        return queueConfigRepository.findById(1L).orElseGet(() -> {
            KitchenQueueConfig config = KitchenQueueConfig.builder()
                    .id(1L)
                    .maxConcurrentOrders(25)
                    .defaultPrepMinutes(20)
                    .slaTargetMinutes(30)
                    .acceptingNewOrders(true)
                    .autoEscalateDelayedOrders(true)
                    .activeShiftRemark("Godavari's Kitchen Main Shift - Pushkar Ghat, Rajamahendravaram")
                    .build();
            return queueConfigRepository.save(config);
        });
    }

    private KitchenTicket findTicketOrThrow(Long ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Kitchen ticket not found with ID: " + ticketId));
    }

    private void appendTimeline(KitchenTicket ticket, KitchenOrderStatus status,
                                String eventType, String description, String actor) {
        KitchenOrderTimeline event = KitchenOrderTimeline.builder()
                .kitchenTicket(ticket)
                .status(status)
                .eventType(eventType)
                .description(description)
                .performedBy((actor != null && !actor.isBlank()) ? actor : "KITCHEN_SYSTEM")
                .eventTime(nowIst())
                .build();
        ticket.getTimelineEvents().add(event);
    }

    // Preparation SLA ends when food becomes READY, not at handover.
    private boolean isPreparationSlaBreached(KitchenTicket ticket, LocalDateTime now) {
        LocalDateTime deadline = ticket.getEstimatedCompletionAt();
        if (deadline == null || ticket.getStatus() == KitchenOrderStatus.CANCELLED) {
            return false;
        }
        if (ticket.getReadyAt() != null) {
            return ticket.getReadyAt().isAfter(deadline);
        }
        if (ticket.getStatus() == KitchenOrderStatus.READY
                || ticket.getStatus() == KitchenOrderStatus.PACKED
                || ticket.getStatus() == KitchenOrderStatus.SERVED) {
            // Legacy records without a ready timestamp cannot be reconstructed reliably.
            return Boolean.TRUE.equals(ticket.getSlaBreached());
        }
        return ACTIVE_STATUSES.contains(ticket.getStatus()) && now.isAfter(deadline);
    }

    private void refreshSlaFlag(KitchenTicket ticket, KitchenQueueConfig config) {
        boolean breached = isPreparationSlaBreached(ticket, nowIst());
        ticket.setSlaBreached(breached);
        if (breached && ticket.getReadyAt() == null
                && (ticket.getStatus() == KitchenOrderStatus.NEW
                    || ticket.getStatus() == KitchenOrderStatus.ACCEPTED
                    || ticket.getStatus() == KitchenOrderStatus.PREPARING)
                && Boolean.TRUE.equals(config.getAutoEscalateDelayedOrders())
                && ticket.getPriority() != KitchenPriority.URGENT) {
            ticket.setPriority(KitchenPriority.URGENT);
        }
    }

    private Comparator<KitchenTicket> priorityQueueComparator() {
        return Comparator
                .comparingInt((KitchenTicket t) -> t.getPriority().getWeight()).reversed()
                .thenComparing(KitchenTicket::getQueuePosition, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(KitchenTicket::getCreatedAt);
    }

    private void reindexActiveQueuePositions() {
        List<KitchenTicket> activeTickets = ticketRepository
                .findByStatusInOrderByQueuePositionAscCreatedAtAsc(ACTIVE_STATUSES);
        activeTickets.sort(priorityQueueComparator());
        for (int i = 0; i < activeTickets.size(); i++) {
            activeTickets.get(i).setQueuePosition(i + 1);
        }
        ticketRepository.saveAll(activeTickets);
    }

    // ==========================================
    // #149 KITCHEN DASHBOARD
    // ==========================================
    @Override
    @Transactional
    public KitchenDashboardResponse getKitchenDashboard() {
        KitchenQueueConfig config = getOrCreateQueueConfig();
        LocalDateTime now = nowIst();
        List<KitchenTicket> activeTickets = ticketRepository
                .findByStatusInOrderByQueuePositionAscCreatedAtAsc(ACTIVE_STATUSES);

        for (KitchenTicket t : activeTickets) {
            refreshSlaFlag(t, config);
        }
        activeTickets.sort(priorityQueueComparator());
        ticketRepository.saveAll(activeTickets);

        long newCount = activeTickets.stream().filter(t -> t.getStatus() == KitchenOrderStatus.NEW).count();
        long acceptedCount = activeTickets.stream().filter(t -> t.getStatus() == KitchenOrderStatus.ACCEPTED).count();
        long preparingCount = activeTickets.stream().filter(t -> t.getStatus() == KitchenOrderStatus.PREPARING).count();
        long readyCount = activeTickets.stream().filter(t -> t.getStatus() == KitchenOrderStatus.READY).count();
        long packedCount = activeTickets.stream().filter(t -> t.getStatus() == KitchenOrderStatus.PACKED).count();
        long urgentCount = activeTickets.stream().filter(t -> t.getPriority() == KitchenPriority.URGENT).count();
        long delayedCount = activeTickets.stream().filter(t -> isPreparationSlaBreached(t, nowIst())).count();

        LocalDate today = now.toLocalDate();
        List<KitchenTicket> todayTickets = ticketRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(
                today.atStartOfDay(), today.atTime(LocalTime.MAX));
        long servedToday = todayTickets.stream()
                .filter(t -> t.getStatus() == KitchenOrderStatus.SERVED)
                .count();

        Map<String, Long> stationBreakdown = new LinkedHashMap<>();
        for (KitchenStation station : KitchenStation.values()) {
            long count = activeTickets.stream().filter(t -> t.getStation() == station).count();
            stationBreakdown.put(station.name(), count);
        }

        int loadPercentage = config.getMaxConcurrentOrders() > 0
                ? (int) Math.min(100, Math.round((activeTickets.size() * 100.0) / config.getMaxConcurrentOrders()))
                : 0;

        List<KitchenTicketResponse> preview = activeTickets.stream()
                .limit(10)
                .map(t -> mapToResponse(t, false))
                .collect(Collectors.toList());

        return KitchenDashboardResponse.builder()
                .kitchenLocation("Godavari's Kitchen, Pushkar Ghat, Rajamahendravaram - 533101")
                .currentTimestampIst(formatIst(now))
                .acceptingNewOrders(config.getAcceptingNewOrders())
                .maxConcurrentOrders(config.getMaxConcurrentOrders())
                .activeLoadPercentage(loadPercentage)
                .newOrdersCount(newCount)
                .acceptedOrdersCount(acceptedCount)
                .preparingOrdersCount(preparingCount)
                .readyOrdersCount(readyCount)
                .packedOrdersCount(packedCount)
                .servedTodayCount(servedToday)
                .urgentPriorityCount(urgentCount)
                .delayedOrdersCount(delayedCount)
                .stationLoadBreakdown(stationBreakdown)
                .activeQueuePreview(preview)
                .build();
    }

    // ==========================================
    // #150 NEW ORDERS
    // ==========================================
    @Override
    @Transactional
    public KitchenTicketResponse createIncomingKitchenOrder(CreateKitchenTicketRequest request) {
        if (request.getOrderType() == PaymentOrderType.CHECKOUT_ORDER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Checkout tickets can only be created by verified admin confirmation.");
        }
        KitchenQueueConfig config = getOrCreateQueueConfig();
        if (!Boolean.TRUE.equals(config.getAcceptingNewOrders())) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Kitchen is currently paused from accepting new orders");
        }

        long activeCount = ticketRepository.countByStatusIn(ACTIVE_STATUSES);
        if (activeCount >= config.getMaxConcurrentOrders()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Kitchen queue capacity (" + config.getMaxConcurrentOrders() + " active orders) reached");
        }

        LocalDateTime now = nowIst();
        int prepMins = (request.getEstimatedPrepMinutes() != null && request.getEstimatedPrepMinutes() > 0)
                ? request.getEstimatedPrepMinutes()
                : config.getDefaultPrepMinutes();

        String kotNumber = "KOT-GK-" + now.format(KOT_DATE_FMT) + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ENGLISH);

        KitchenTicket ticket = KitchenTicket.builder()
                .kotNumber(kotNumber)
                .referenceOrderId(request.getReferenceOrderId())
                .orderType(request.getOrderType())
                .tableNumber(request.getTableNumber())
                .customerName(request.getCustomerName().trim())
                .customerPhone(request.getCustomerPhone())
                .orderItemsSummary(request.getOrderItemsSummary().trim())
                .itemCount(request.getItemCount())
                .status(KitchenOrderStatus.NEW)
                .priority(request.getPriority() != null ? request.getPriority() : KitchenPriority.NORMAL)
                .station(request.getStation() != null ? request.getStation() : KitchenStation.MAIN_KITCHEN)
                .queuePosition((int) activeCount + 1)
                .kitchenNotes(request.getKitchenNotes())
                .estimatedPrepMinutes(prepMins)
                .estimatedCompletionAt(now.plusMinutes(prepMins))
                .slaBreached(false)
                .build();

        appendTimeline(ticket, KitchenOrderStatus.NEW, "ORDER_RECEIVED",
                "Incoming " + request.getOrderType() + " order #" + request.getReferenceOrderId()
                        + " queued at " + ticket.getStation() + " (ETA: " + prepMins + " mins)",
                "ORDER_DISPATCHER");

        KitchenTicket saved = ticketRepository.save(ticket);
        reindexActiveQueuePositions();
        return mapToResponse(findTicketOrThrow(saved.getId()), true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<KitchenTicketResponse> getNewOrders() {
        return ticketRepository.findByStatusOrderByQueuePositionAscCreatedAtAsc(KitchenOrderStatus.NEW)
                .stream()
                .sorted(priorityQueueComparator())
                .map(t -> mapToResponse(t, false))
                .collect(Collectors.toList());
    }

    // ==========================================
    // #151 ACCEPT ORDERS
    // ==========================================
    @Override
    @Transactional
    public KitchenTicketResponse acceptOrder(Long ticketId, AcceptKitchenOrderRequest request) {
        KitchenTicket ticket = findTicketOrThrow(ticketId);
        Order checkout = CheckoutFulfillmentGuard.requireKitchenStage(entityManager, ticket, OrderStatus.CONFIRMED);
        if (ticket.getStatus() != KitchenOrderStatus.NEW) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only NEW tickets can be accepted. Current status: " + ticket.getStatus());
        }

        LocalDateTime now = nowIst();
        String chef = (request != null && request.getAssignedChef() != null && !request.getAssignedChef().isBlank())
                ? request.getAssignedChef().trim()
                : "Head Chef Rao";

        if (request != null && request.getStation() != null) {
            ticket.setStation(request.getStation());
        }
        if (request != null && request.getEstimatedPrepMinutes() != null && request.getEstimatedPrepMinutes() > 0) {
            ticket.setEstimatedPrepMinutes(request.getEstimatedPrepMinutes());
            ticket.setEstimatedCompletionAt(now.plusMinutes(request.getEstimatedPrepMinutes()));
        }
        if (request != null && request.getNote() != null && !request.getNote().isBlank()) {
            String existing = ticket.getKitchenNotes();
            ticket.setKitchenNotes((existing == null || existing.isBlank())
                    ? request.getNote().trim()
                    : existing + " | " + request.getNote().trim());
        }

        ticket.setAssignedChef(chef);
        ticket.setStatus(KitchenOrderStatus.ACCEPTED);
        ticket.setAcceptedAt(now);

        appendTimeline(ticket, KitchenOrderStatus.ACCEPTED, "ORDER_ACCEPTED",
                "Ticket accepted by " + chef + " at station " + ticket.getStation(),
                chef);

        KitchenTicket saved = ticketRepository.save(ticket);
        return mapToResponse(saved, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<KitchenTicketResponse> getOrdersByStatus(KitchenOrderStatus status) {
        return ticketRepository.findByStatusOrderByQueuePositionAscCreatedAtAsc(status)
                .stream()
                .sorted(priorityQueueComparator())
                .map(t -> mapToResponse(t, false))
                .collect(Collectors.toList());
    }

    // ==========================================
    // #254 PREPARING WHATSAPP NOTIFICATION
    // ==========================================
    private void sendPreparingWhatsAppNotification(KitchenTicket ticket) {
        if (!whatsappEnabled) {
            log.info("WhatsApp disabled. Preparing notification skipped for KOT: {}", ticket.getKotNumber());
            return;
        }

        if (ticket.getCustomerPhone() == null || ticket.getCustomerPhone().isBlank()) {
            log.warn("Customer phone missing for KOT: {}", ticket.getKotNumber());
            return;
        }

        if (whatsappPhoneNumberId == null || whatsappPhoneNumberId.isBlank()
                || whatsappAccessToken == null || whatsappAccessToken.isBlank()) {
            log.warn("WhatsApp configuration incomplete. Preparing notification skipped for KOT: {}",
                    ticket.getKotNumber());
            return;
        }

        try {
            String message = String.format(
                    "Namaste %s! Your order #%s is now being prepared at Godavari's Kitchen. KOT: %s. We will notify you when it is ready.",
                    ticket.getCustomerName(),
                    ticket.getReferenceOrderId(),
                    ticket.getKotNumber());

            String endpoint = whatsappApiUrl + "/" + whatsappPhoneNumberId + "/messages";
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(whatsappAccessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = Map.of(
                    "messaging_product", "whatsapp",
                    "to", ticket.getCustomerPhone().replace("+", "").replaceAll("\\s+", ""),
                    "type", "text",
                    "text", Map.of("body", message));

            RestTemplate restTemplate = new RestTemplate();
            ResponseEntity<String> response = restTemplate.postForEntity(
                    endpoint, new HttpEntity<>(body, headers), String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("WhatsApp accepted preparing notification for KOT: {}", ticket.getKotNumber());
            } else {
                log.warn("WhatsApp did not accept preparing notification for KOT: {}. HTTP status: {}",
                        ticket.getKotNumber(), response.getStatusCode());
            }
        } catch (Exception ex) {
            // Notification failure must not roll back the kitchen status update.
            log.error("Preparing WhatsApp notification failed for KOT: {}", ticket.getKotNumber(), ex);
        }
    }

    // ==========================================
    // #152 PREPARING
    // ==========================================
    @Override
    @Transactional
    public KitchenTicketResponse markPreparing(Long ticketId, KitchenStatusActionRequest request) {
        KitchenTicket ticket = findTicketOrThrow(ticketId);
        Order checkout = CheckoutFulfillmentGuard.requireKitchenStage(entityManager, ticket, OrderStatus.CONFIRMED);
        if (ticket.getStatus() != KitchenOrderStatus.ACCEPTED && ticket.getStatus() != KitchenOrderStatus.NEW) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ticket must be NEW or ACCEPTED before moving to PREPARING. Current status: " + ticket.getStatus());
        }

        LocalDateTime now = nowIst();
        String chef = (request != null && request.getStaffName() != null && !request.getStaffName().isBlank())
                ? request.getStaffName().trim()
                : (ticket.getAssignedChef() != null ? ticket.getAssignedChef() : "Chef");

        if (ticket.getAcceptedAt() == null) {
            ticket.setAcceptedAt(now);
        }
        ticket.setAssignedChef(chef);
        ticket.setStatus(KitchenOrderStatus.PREPARING);
        if (checkout != null) checkout.setStatus(OrderStatus.PREPARING);
        ticket.setPreparingStartedAt(now);

        String extra = (request != null && request.getNote() != null && !request.getNote().isBlank())
                ? " (" + request.getNote().trim() + ")" : "";
        appendTimeline(ticket, KitchenOrderStatus.PREPARING, "PREPARATION_STARTED",
                "Cooking started at " + ticket.getStation() + " by " + chef + extra,
                chef);

        KitchenTicket saved = ticketRepository.save(ticket);

        // Send only after a valid transition into PREPARING.
        sendPreparingWhatsAppNotification(saved);

        return mapToResponse(saved, true);
    }

    // ==========================================
    // #153 READY
    // ==========================================
    @Override
    @Transactional
    public KitchenTicketResponse markReady(Long ticketId, KitchenStatusActionRequest request) {
        KitchenTicket ticket = findTicketOrThrow(ticketId);
        Order checkout = CheckoutFulfillmentGuard.requireKitchenStage(entityManager, ticket, OrderStatus.PREPARING);
        if ((checkout != null && ticket.getStatus() != KitchenOrderStatus.PREPARING)
                || (ticket.getStatus() != KitchenOrderStatus.PREPARING && ticket.getStatus() != KitchenOrderStatus.ACCEPTED)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ticket must be PREPARING before marking READY. Current status: " + ticket.getStatus());
        }

        LocalDateTime now = nowIst();
        String staff = (request != null && request.getStaffName() != null && !request.getStaffName().isBlank())
                ? request.getStaffName().trim()
                : (ticket.getAssignedChef() != null ? ticket.getAssignedChef() : "Kitchen Line");

        LocalDateTime startRef = ticket.getPreparingStartedAt() != null
                ? ticket.getPreparingStartedAt()
                : ticket.getCreatedAt();
        long prepDuration = Math.max(1L, Duration.between(startRef, now).toMinutes());

        ticket.setStatus(KitchenOrderStatus.READY);
        if (checkout != null) checkout.setStatus(OrderStatus.READY);
        ticket.setReadyAt(now);
        ticket.setActualPrepMinutes(prepDuration);
        ticket.setSlaBreached(isPreparationSlaBreached(ticket, now));

        String nextStepHint = isDineInOrder(ticket)
                ? "Ready for table service"
                : "Ready for packing counter";

        appendTimeline(ticket, KitchenOrderStatus.READY, "ORDER_READY",
                "Dishes prepared in " + prepDuration + " mins — " + nextStepHint,
                staff);

        return mapToResponse(ticketRepository.save(ticket), true);
    }

    // ==========================================
    // #255 PACKED WHATSAPP NOTIFICATION
    // ==========================================
    private void sendPackedWhatsAppNotification(KitchenTicket ticket) {
        if (!whatsappEnabled) {
            log.info("WhatsApp disabled. Packed notification skipped for KOT: {}", ticket.getKotNumber());
            return;
        }

        if (ticket.getCustomerPhone() == null || ticket.getCustomerPhone().isBlank()) {
            log.warn("Customer phone missing for packed notification, KOT: {}", ticket.getKotNumber());
            return;
        }

        if (whatsappPhoneNumberId == null || whatsappPhoneNumberId.isBlank()
                || whatsappAccessToken == null || whatsappAccessToken.isBlank()) {
            log.warn("WhatsApp configuration incomplete. Packed notification skipped for KOT: {}",
                    ticket.getKotNumber());
            return;
        }

        try {
            String message = String.format(
                    "Namaste %s! Your order #%s has been packed and quality-checked at Godavari's Kitchen. KOT: %s. It is ready for the next handover step.",
                    ticket.getCustomerName(), ticket.getReferenceOrderId(), ticket.getKotNumber());

            String endpoint = whatsappApiUrl + "/" + whatsappPhoneNumberId + "/messages";
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(whatsappAccessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = Map.of(
                    "messaging_product", "whatsapp",
                    "to", ticket.getCustomerPhone().replace("+", "").replaceAll("\\s+", ""),
                    "type", "text",
                    "text", Map.of("body", message));

            ResponseEntity<String> response = new RestTemplate().postForEntity(
                    endpoint, new HttpEntity<>(body, headers), String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("WhatsApp accepted packed notification for KOT: {}", ticket.getKotNumber());
            } else {
                log.warn("WhatsApp did not accept packed notification for KOT: {}. HTTP status: {}",
                        ticket.getKotNumber(), response.getStatusCode());
            }
        } catch (Exception ex) {
            // Notification failure must not roll back the packed status transition.
            log.error("Packed WhatsApp notification failed for KOT: {}", ticket.getKotNumber(), ex);
        }
    }

    // ==========================================
    // #154 PACKED
    // ==========================================
    @Override
    @Transactional
    public KitchenTicketResponse markPacked(Long ticketId, KitchenStatusActionRequest request) {
        KitchenTicket ticket = findTicketOrThrow(ticketId);
        Order checkout = CheckoutFulfillmentGuard.requireKitchenStage(entityManager, ticket, OrderStatus.READY);
        if (ticket.getStatus() != KitchenOrderStatus.READY) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only READY tickets can be marked PACKED. Current status: " + ticket.getStatus());
        }

        LocalDateTime now = nowIst();
        String packer = (request != null && request.getStaffName() != null && !request.getStaffName().isBlank())
                ? request.getStaffName().trim()
                : "Packing Desk";

        ticket.setStatus(KitchenOrderStatus.PACKED);
        ticket.setPackedBy(packer);
        ticket.setPackedAt(now);

        String remark = (request != null && request.getNote() != null && !request.getNote().isBlank())
                ? " | Note: " + request.getNote().trim() : "";

        appendTimeline(ticket, KitchenOrderStatus.PACKED, "ORDER_PACKED",
                "Order sealed & quality-checked by " + packer + " for " + ticket.getOrderType() + remark,
                packer);

        KitchenTicket saved = ticketRepository.save(ticket);

        // Send only after a valid transition into PACKED.
        sendPackedWhatsAppNotification(saved);

        return mapToResponse(saved, true);
    }

    // ==========================================
    // #155 SERVED
    // ==========================================
    @Override
    @Transactional
    public KitchenTicketResponse markServed(Long ticketId, KitchenStatusActionRequest request) {
        KitchenTicket ticket = findTicketOrThrow(ticketId);
        if (CheckoutFulfillmentGuard.isCheckoutTicket(ticket)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Delivery checkout tickets must be handed over by the delivery workflow, not marked served.");
        }
        if (ticket.getStatus() != KitchenOrderStatus.READY && ticket.getStatus() != KitchenOrderStatus.PACKED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ticket must be READY or PACKED before marking SERVED. Current status: " + ticket.getStatus());
        }

        LocalDateTime now = nowIst();
        boolean dineIn = isDineInOrder(ticket);

        String server = (request != null && request.getStaffName() != null && !request.getStaffName().isBlank())
                ? request.getStaffName().trim()
                : (dineIn ? "Steward Staff" : "Dispatch Counter");

        if (ticket.getActualPrepMinutes() == null) {
            long prepDuration = Math.max(1L, Duration.between(ticket.getCreatedAt(), now).toMinutes());
            ticket.setActualPrepMinutes(prepDuration);
        }

        ticket.setStatus(KitchenOrderStatus.SERVED);
        ticket.setServedBy(server);
        ticket.setServedAt(now);
        ticket.setCompletedAt(now);
        ticket.setQueuePosition(0);

        String handoffMsg = dineIn
                ? "Served to Table " + (ticket.getTableNumber() != null ? ticket.getTableNumber() : "N/A") + " by " + server
                : "Handed over to delivery/pickup partner by " + server;

        appendTimeline(ticket, KitchenOrderStatus.SERVED, "ORDER_SERVED", handoffMsg, server);

        KitchenTicket saved = ticketRepository.save(ticket);
        reindexActiveQueuePositions();
        return mapToResponse(saved, true);
    }

    // ==========================================
    // #156 PRIORITY QUEUE
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public List<KitchenTicketResponse> getPriorityQueue(KitchenStation station) {
        List<KitchenTicket> tickets = (station != null)
                ? ticketRepository.findByStationAndStatusInOrderByQueuePositionAscCreatedAtAsc(station, ACTIVE_STATUSES)
                : ticketRepository.findByStatusInOrderByQueuePositionAscCreatedAtAsc(ACTIVE_STATUSES);

        return tickets.stream()
                .sorted(priorityQueueComparator())
                .map(t -> mapToResponse(t, false))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public KitchenTicketResponse updateTicketPriority(Long ticketId, KitchenPriorityRequest request) {
        KitchenTicket ticket = findTicketOrThrow(ticketId);
        CheckoutFulfillmentGuard.lockForKitchenAction(entityManager, ticket);
        if (!ACTIVE_STATUSES.contains(ticket.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot change priority of a completed or cancelled ticket");
        }

        KitchenPriority previousPriority = ticket.getPriority();
        ticket.setPriority(request.getPriority());
        if (request.getNewQueuePosition() != null && request.getNewQueuePosition() > 0) {
            ticket.setQueuePosition(request.getNewQueuePosition());
        } else if (request.getPriority() == KitchenPriority.URGENT) {
            ticket.setQueuePosition(1);
        }

        String actor = (request.getUpdatedBy() != null && !request.getUpdatedBy().isBlank())
                ? request.getUpdatedBy().trim() : "KITCHEN_MANAGER";
        String reason = (request.getReason() != null && !request.getReason().isBlank())
                ? " — Reason: " + request.getReason().trim() : "";

        appendTimeline(ticket, ticket.getStatus(), "PRIORITY_UPDATED",
                "Priority changed from " + previousPriority + " to " + request.getPriority() + reason,
                actor);

        ticketRepository.save(ticket);
        reindexActiveQueuePositions();
        return mapToResponse(findTicketOrThrow(ticketId), true);
    }

    // ==========================================
    // #157 KITCHEN NOTES
    // ==========================================
    @Override
    @Transactional
    public KitchenTicketResponse updateKitchenNotes(Long ticketId, KitchenNoteRequest request) {
        KitchenTicket ticket = findTicketOrThrow(ticketId);
        CheckoutFulfillmentGuard.lockForKitchenAction(entityManager, ticket);
        String incomingNote = request.getNote().trim();
        boolean append = request.getAppendToExisting() == null || Boolean.TRUE.equals(request.getAppendToExisting());

        if (append && ticket.getKitchenNotes() != null && !ticket.getKitchenNotes().isBlank()) {
            ticket.setKitchenNotes(ticket.getKitchenNotes() + " | " + incomingNote);
        } else {
            ticket.setKitchenNotes(incomingNote);
        }

        String actor = (request.getAddedBy() != null && !request.getAddedBy().isBlank())
                ? request.getAddedBy().trim() : "CHEF_DESK";

        appendTimeline(ticket, ticket.getStatus(), "KITCHEN_NOTE_UPDATED",
                "Kitchen note recorded: \"" + incomingNote + "\"",
                actor);

        return mapToResponse(ticketRepository.save(ticket), true);
    }

    // ==========================================
    // #158 ESTIMATED COMPLETION TIME
    // ==========================================
    @Override
    @Transactional
    public KitchenTicketResponse updateEstimatedCompletionTime(Long ticketId, KitchenEtaRequest request) {
        KitchenTicket ticket = findTicketOrThrow(ticketId);
        CheckoutFulfillmentGuard.lockForKitchenAction(entityManager, ticket);
        if (!ACTIVE_STATUSES.contains(ticket.getStatus()) || ticket.getReadyAt() != null
                || ticket.getStatus() == KitchenOrderStatus.READY
                || ticket.getStatus() == KitchenOrderStatus.PACKED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot update ETA for a ticket that is already " + ticket.getStatus());
        }

        LocalDateTime now = nowIst();
        int newPrepMins = request.getEstimatedPrepMinutes();
        LocalDateTime newEta = now.plusMinutes(newPrepMins);

        ticket.setEstimatedPrepMinutes(newPrepMins);
        ticket.setEstimatedCompletionAt(newEta);
        ticket.setSlaBreached(isPreparationSlaBreached(ticket, now));

        String actor = (request.getUpdatedBy() != null && !request.getUpdatedBy().isBlank())
                ? request.getUpdatedBy().trim() : "EXPEDITOR";
        String reason = (request.getReason() != null && !request.getReason().isBlank())
                ? " (" + request.getReason().trim() + ")" : "";

        appendTimeline(ticket, ticket.getStatus(), "ETA_UPDATED",
                "Estimated completion updated to " + formatIst(newEta) + " (+" + newPrepMins + " mins)" + reason,
                actor);

        return mapToResponse(ticketRepository.save(ticket), true);
    }

    // ==========================================
    // #159 DAILY SUMMARY
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public KitchenDailySummaryResponse getDailySummary(LocalDate date) {
        LocalDate targetDate = (date != null) ? date : nowIst().toLocalDate();
        List<KitchenTicket> tickets = ticketRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(
                targetDate.atStartOfDay(), targetDate.atTime(LocalTime.MAX));

        long completed = tickets.stream().filter(t -> COMPLETED_STATUSES.contains(t.getStatus())).count();
        long active = tickets.stream().filter(t -> ACTIVE_STATUSES.contains(t.getStatus())).count();
        long cancelled = tickets.stream().filter(t -> t.getStatus() == KitchenOrderStatus.CANCELLED).count();
        int totalItems = tickets.stream().mapToInt(t -> t.getItemCount() != null ? t.getItemCount() : 0).sum();
        long slaBreached = tickets.stream().filter(t -> isPreparationSlaBreached(t, nowIst())).count();

        double avgPrep = tickets.stream()
                .filter(t -> t.getActualPrepMinutes() != null)
                .mapToLong(KitchenTicket::getActualPrepMinutes)
                .average()
                .orElse(0.0);

        Map<String, Long> byOrderType = tickets.stream()
                .collect(Collectors.groupingBy(t -> t.getOrderType().name(), Collectors.counting()));

        Map<String, Long> byStation = tickets.stream()
                .collect(Collectors.groupingBy(t -> t.getStation().name(), Collectors.counting()));

        return KitchenDailySummaryResponse.builder()
                .summaryDate(targetDate.format(DATE_FMT))
                .branchName("Godavari's Kitchen — Pushkar Ghat, Rajamahendravaram")
                .totalTicketsReceived((long) tickets.size())
                .completedOrdersCount(completed)
                .activeOrdersCount(active)
                .cancelledOrdersCount(cancelled)
                .totalItemsPrepared(totalItems)
                .averagePrepMinutes(Math.round(avgPrep * 100.0) / 100.0)
                .slaBreachedCount(slaBreached)
                .breakdownByOrderType(byOrderType)
                .breakdownByStation(byStation)
                .build();
    }

    // ==========================================
    // #160 KITCHEN PERFORMANCE
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public KitchenPerformanceResponse getKitchenPerformance(Integer days) {
        KitchenQueueConfig config = getOrCreateQueueConfig();
        int lookbackDays = (days != null && days > 0) ? days : 7;
        LocalDateTime now = nowIst();
        LocalDateTime start = now.minusDays(lookbackDays).with(LocalTime.MIN);

        List<KitchenTicket> windowTickets = ticketRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(start, now);
        List<KitchenTicket> completedTickets = windowTickets.stream()
                .filter(t -> COMPLETED_STATUSES.contains(t.getStatus()) || t.getActualPrepMinutes() != null)
                .collect(Collectors.toList());

        long totalCompleted = completedTickets.size();
        long delayedCount = completedTickets.stream().filter(t -> isPreparationSlaBreached(t, nowIst())).count();
        long onTimeCount = Math.max(0, totalCompleted - delayedCount);

        double slaCompliance = totalCompleted > 0
                ? Math.round((onTimeCount * 10000.0) / totalCompleted) / 100.0
                : 100.0;

        double avgPrep = completedTickets.stream()
                .filter(t -> t.getActualPrepMinutes() != null)
                .mapToLong(KitchenTicket::getActualPrepMinutes)
                .average()
                .orElse(0.0);

        long fastestPrep = completedTickets.stream()
                .filter(t -> t.getActualPrepMinutes() != null)
                .mapToLong(KitchenTicket::getActualPrepMinutes)
                .min()
                .orElse(0L);

        long slowestPrep = completedTickets.stream()
                .filter(t -> t.getActualPrepMinutes() != null)
                .mapToLong(KitchenTicket::getActualPrepMinutes)
                .max()
                .orElse(0L);

        String rating = slaCompliance >= 95.0 ? "EXCELLENT"
                : slaCompliance >= 85.0 ? "GOOD"
                : slaCompliance >= 70.0 ? "NEEDS_ATTENTION"
                : "CRITICAL";

        Map<String, Long> chefOrders = completedTickets.stream()
                .filter(t -> t.getAssignedChef() != null)
                .collect(Collectors.groupingBy(KitchenTicket::getAssignedChef, Collectors.counting()));

        Map<String, Double> stationAvgPrep = completedTickets.stream()
                .filter(t -> t.getActualPrepMinutes() != null)
                .collect(Collectors.groupingBy(
                        t -> t.getStation().name(),
                        Collectors.averagingLong(KitchenTicket::getActualPrepMinutes)
                ));

        return KitchenPerformanceResponse.builder()
                .evaluationWindow("Last " + lookbackDays + " day(s)")
                .slaTargetMinutes(config.getSlaTargetMinutes())
                .totalCompletedTickets(totalCompleted)
                .onTimeTicketsCount(onTimeCount)
                .delayedTicketsCount(delayedCount)
                .slaCompliancePercentage(slaCompliance)
                .averagePrepMinutes(Math.round(avgPrep * 100.0) / 100.0)
                .fastestPrepMinutes(fastestPrep)
                .slowestPrepMinutes(slowestPrep)
                .performanceRating(rating)
                .chefCompletedOrders(chefOrders)
                .stationAveragePrepMinutes(stationAvgPrep)
                .build();
    }

    // ==========================================
    // #161 COMPLETED ORDERS
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public List<KitchenTicketResponse> getCompletedOrders(LocalDate date) {
        List<KitchenTicket> tickets;
        if (date != null) {
            tickets = ticketRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(
                    date.atStartOfDay(), date.atTime(LocalTime.MAX))
                    .stream()
                    .filter(t -> COMPLETED_STATUSES.contains(t.getStatus()))
                    .collect(Collectors.toList());
        } else {
            tickets = ticketRepository.findByStatusOrderByQueuePositionAscCreatedAtAsc(KitchenOrderStatus.SERVED);
            tickets.sort(Comparator.comparing(KitchenTicket::getCompletedAt,
                    Comparator.nullsLast(Comparator.reverseOrder())));
        }
        return tickets.stream()
                .map(t -> mapToResponse(t, false))
                .collect(Collectors.toList());
    }

    // ==========================================
    // #162 ORDER TIMELINE
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public List<KitchenTimelineEventResponse> getOrderTimeline(Long ticketId) {
        findTicketOrThrow(ticketId);
        return timelineRepository.findByKitchenTicketIdOrderByEventTimeAsc(ticketId)
                .stream()
                .map(this::mapTimelineEvent)
                .collect(Collectors.toList());
    }

    // ==========================================
    // #163 QUEUE MANAGEMENT
    // ==========================================
    @Override
    @Transactional(readOnly = true)
    public KitchenQueueOverviewResponse getQueueOverview() {
        KitchenQueueConfig config = getOrCreateQueueConfig();
        List<KitchenTicket> activeTickets = ticketRepository
                .findByStatusInOrderByQueuePositionAscCreatedAtAsc(ACTIVE_STATUSES);
        activeTickets.sort(priorityQueueComparator());

        int availableSlots = Math.max(0, config.getMaxConcurrentOrders() - activeTickets.size());

        return KitchenQueueOverviewResponse.builder()
                .maxConcurrentOrders(config.getMaxConcurrentOrders())
                .defaultPrepMinutes(config.getDefaultPrepMinutes())
                .slaTargetMinutes(config.getSlaTargetMinutes())
                .acceptingNewOrders(config.getAcceptingNewOrders())
                .autoEscalateDelayedOrders(config.getAutoEscalateDelayedOrders())
                .activeShiftRemark(config.getActiveShiftRemark())
                .activeTicketsInQueue(activeTickets.size())
                .availableCapacitySlots(availableSlots)
                .orderedActiveQueue(activeTickets.stream()
                        .map(t -> mapToResponse(t, false))
                        .collect(Collectors.toList()))
                .build();
    }

    @Override
    @Transactional
    public KitchenQueueOverviewResponse manageQueue(QueueManagementRequest request) {
        KitchenQueueConfig config = getOrCreateQueueConfig();

        if (request != null) {
            if (request.getMaxConcurrentOrders() != null && request.getMaxConcurrentOrders() > 0) {
                config.setMaxConcurrentOrders(request.getMaxConcurrentOrders());
            }
            if (request.getDefaultPrepMinutes() != null && request.getDefaultPrepMinutes() > 0) {
                config.setDefaultPrepMinutes(request.getDefaultPrepMinutes());
            }
            if (request.getSlaTargetMinutes() != null && request.getSlaTargetMinutes() > 0) {
                config.setSlaTargetMinutes(request.getSlaTargetMinutes());
            }
            if (request.getAcceptingNewOrders() != null) {
                config.setAcceptingNewOrders(request.getAcceptingNewOrders());
            }
            if (request.getAutoEscalateDelayedOrders() != null) {
                config.setAutoEscalateDelayedOrders(request.getAutoEscalateDelayedOrders());
            }
            if (request.getActiveShiftRemark() != null && !request.getActiveShiftRemark().isBlank()) {
                config.setActiveShiftRemark(request.getActiveShiftRemark().trim());
            }
            queueConfigRepository.save(config);

            if (request.getOrderedTicketIds() != null && !request.getOrderedTicketIds().isEmpty()) {
                int pos = 1;
                for (Long id : request.getOrderedTicketIds()) {
                    KitchenTicket ticket = findTicketOrThrow(id);
                    if (ACTIVE_STATUSES.contains(ticket.getStatus())) {
                        ticket.setQueuePosition(pos++);
                        appendTimeline(ticket, ticket.getStatus(), "QUEUE_REORDERED",
                                "Queue position manually set to #" + ticket.getQueuePosition(),
                                "KITCHEN_EXPEDITOR");
                        ticketRepository.save(ticket);
                    }
                }
            } else if (Boolean.TRUE.equals(request.getAutoBalanceQueue())) {
                reindexActiveQueuePositions();
            }
        }

        return getQueueOverview();
    }

    // ==========================================
    // MAPPERS
    // ==========================================
    private KitchenTicketResponse mapToResponse(KitchenTicket t, boolean includeTimeline) {
        LocalDateTime now = nowIst();
        Long remainingMins = null;
        if (t.getEstimatedCompletionAt() != null && t.getReadyAt() == null
                && (t.getStatus() == KitchenOrderStatus.NEW
                    || t.getStatus() == KitchenOrderStatus.ACCEPTED
                    || t.getStatus() == KitchenOrderStatus.PREPARING)) {
            remainingMins = Math.max(0L, Duration.between(now, t.getEstimatedCompletionAt()).toMinutes());
        }

        List<KitchenTimelineEventResponse> timelineList = new ArrayList<>();
        if (includeTimeline && t.getTimelineEvents() != null) {
            timelineList = t.getTimelineEvents().stream()
                    .map(this::mapTimelineEvent)
                    .collect(Collectors.toList());
        }

        return KitchenTicketResponse.builder()
                .id(t.getId())
                .kotNumber(t.getKotNumber())
                .referenceOrderId(t.getReferenceOrderId())
                .orderType(t.getOrderType())
                .tableNumber(t.getTableNumber())
                .customerName(t.getCustomerName())
                .customerPhone(t.getCustomerPhone())
                .orderItemsSummary(t.getOrderItemsSummary())
                .itemCount(t.getItemCount())
                .status(t.getStatus())
                .priority(t.getPriority())
                .station(t.getStation())
                .queuePosition(t.getQueuePosition())
                .assignedChef(t.getAssignedChef())
                .packedBy(t.getPackedBy())
                .servedBy(t.getServedBy())
                .kitchenNotes(t.getKitchenNotes())
                .estimatedPrepMinutes(t.getEstimatedPrepMinutes())
                .remainingMinutes(remainingMins)
                .estimatedCompletionAt(formatIst(t.getEstimatedCompletionAt()))
                .acceptedAt(formatIst(t.getAcceptedAt()))
                .preparingStartedAt(formatIst(t.getPreparingStartedAt()))
                .readyAt(formatIst(t.getReadyAt()))
                .packedAt(formatIst(t.getPackedAt()))
                .servedAt(formatIst(t.getServedAt()))
                .completedAt(formatIst(t.getCompletedAt()))
                .actualPrepMinutes(t.getActualPrepMinutes())
                .slaBreached(isPreparationSlaBreached(t, now))
                .createdAt(formatIst(t.getCreatedAt()))
                .updatedAt(formatIst(t.getUpdatedAt()))
                .timeline(timelineList)
                .build();
    }

    private KitchenTimelineEventResponse mapTimelineEvent(KitchenOrderTimeline e) {
        return KitchenTimelineEventResponse.builder()
                .id(e.getId())
                .status(e.getStatus())
                .eventType(e.getEventType())
                .description(e.getDescription())
                .performedBy(e.getPerformedBy())
                .eventTime(formatIst(e.getEventTime()))
                .build();
    }
}