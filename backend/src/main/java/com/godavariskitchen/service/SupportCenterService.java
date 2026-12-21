package com.godavariskitchen.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.AssignTicketRequest;
import com.godavariskitchen.dto.request.CreateSupportTicketRequest;
import com.godavariskitchen.dto.request.SupportFaqRequest;
import com.godavariskitchen.dto.request.TicketRatingRequest;
import com.godavariskitchen.dto.request.TicketReplyRequest;
import com.godavariskitchen.dto.response.SupportTicketDetailResponse;
import com.godavariskitchen.dto.response.TicketCategoryResponse;
import com.godavariskitchen.entity.SupportFaq;
import com.godavariskitchen.entity.SupportTicket;
import com.godavariskitchen.entity.SupportTicketMessage;
import com.godavariskitchen.enums.TicketCategory;
import com.godavariskitchen.enums.TicketPriority;
import com.godavariskitchen.enums.TicketStatus;
import com.godavariskitchen.repository.SupportFaqRepository;
import com.godavariskitchen.repository.SupportTicketMessageRepository;
import com.godavariskitchen.repository.SupportTicketRepository;

@Service
public class SupportCenterService {

    private final SupportTicketRepository ticketRepository;
    private final SupportTicketMessageRepository messageRepository;
    private final SupportFaqRepository faqRepository;

    public SupportCenterService(
            SupportTicketRepository ticketRepository,
            SupportTicketMessageRepository messageRepository,
            SupportFaqRepository faqRepository) {
        this.ticketRepository = ticketRepository;
        this.messageRepository = messageRepository;
        this.faqRepository = faqRepository;
    }

    // #217 Support Dashboard
    public Map<String, Object> getSupportDashboard() {
        List<SupportTicket> allTickets = ticketRepository.findAll();
        Map<String, Object> dashboard = new LinkedHashMap<>();
        dashboard.put("totalTickets", allTickets.size());
        dashboard.put("openTickets", ticketRepository.countByStatus(TicketStatus.OPEN));
        dashboard.put("inProgressTickets", ticketRepository.countByStatus(TicketStatus.IN_PROGRESS));
        dashboard.put("reopenedTickets", ticketRepository.countByStatus(TicketStatus.REOPENED));
        dashboard.put("resolvedTickets", ticketRepository.countByStatus(TicketStatus.RESOLVED));
        dashboard.put("closedTickets", ticketRepository.countByStatus(TicketStatus.CLOSED));
        dashboard.put("urgentPriorityTickets", ticketRepository.countByPriority(TicketPriority.URGENT));
        dashboard.put("highPriorityTickets", ticketRepository.countByPriority(TicketPriority.HIGH));
        dashboard.put("unassignedTickets", allTickets.stream()
                .filter(t -> t.getAssignedStaffEmail() == null && t.getStatus() != TicketStatus.CLOSED)
                .count());
        dashboard.put("activeFaqsCount", faqRepository.findByActiveTrueOrderByDisplayOrderAsc().size());
        return dashboard;
    }

    // #218 Ticket Creation
    @Transactional
    public SupportTicketDetailResponse createTicket(CreateSupportTicketRequest req, String customerEmail) {
        SupportTicket ticket = new SupportTicket();
        ticket.setTicketNumber("TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        ticket.setCustomerName(customerEmail != null && customerEmail.contains("@")
                ? customerEmail.substring(0, customerEmail.indexOf('@'))
                : "Valued Customer");
        ticket.setCustomerEmail(customerEmail);
        ticket.setSubject(req.getSubject());
        ticket.setDescription(req.getDescription());
        ticket.setCategory(req.getCategory() != null ? req.getCategory() : TicketCategory.OTHER);
        ticket.setPriority(req.getPriority() != null ? req.getPriority() : TicketPriority.MEDIUM);
        ticket.setOrderId(req.getOrderId());
        ticket.setReferenceOrderId(req.getOrderId());
        ticket.setWhatsappUpdatesEnabled(req.getWhatsappUpdatesEnabled() == null || req.getWhatsappUpdatesEnabled());
        ticket.setEmailUpdatesEnabled(req.getEmailUpdatesEnabled() == null || req.getEmailUpdatesEnabled());
        ticket.setStatus(TicketStatus.OPEN);
        dispatchChannelNotifications(ticket, "Ticket created: " + ticket.getSubject());

        SupportTicket saved = ticketRepository.save(ticket);

        SupportTicketMessage initialMsg = new SupportTicketMessage();
        initialMsg.setTicketId(saved.getId());
        initialMsg.setSenderEmail(customerEmail);
        initialMsg.setSenderRole("CUSTOMER");
        initialMsg.setMessage(req.getDescription());
        initialMsg.setInternalNote(false);
        messageRepository.save(initialMsg);

        return new SupportTicketDetailResponse(saved, messageRepository.findByTicketIdOrderByCreatedAtAsc(saved.getId()));
    }

    // #219 Ticket Categories
    public List<TicketCategoryResponse> getTicketCategories() {
        return Arrays.stream(TicketCategory.values())
                .map(c -> new TicketCategoryResponse(c.name(), c.name().replace("_", " ")))
                .collect(Collectors.toList());
    }

    public List<SupportTicket> getAllTickets(TicketStatus status, TicketCategory category, TicketPriority priority) {
        if (status != null) return ticketRepository.findByStatusOrderByCreatedAtDesc(status);
        if (category != null) return ticketRepository.findByCategoryOrderByCreatedAtDesc(category);
        if (priority != null) return ticketRepository.findByPriorityOrderByCreatedAtDesc(priority);
        return ticketRepository.findAll();
    }

    // #220 Ticket Priority
    @Transactional
    public SupportTicket updatePriority(Long ticketId, TicketPriority priority) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        ticket.setPriority(priority);
        return ticketRepository.save(ticket);
    }

    // #221 Assign Support Staff
    @Transactional
    public SupportTicket assignStaff(Long ticketId, AssignTicketRequest req) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        ticket.setAssignedStaffEmail(req.getStaffEmail());
        ticket.setAssignedStaffName(req.getStaffName() != null ? req.getStaffName() : req.getStaffEmail());
        ticket.setAssignedTo(ticket.getAssignedStaffName());
        if (ticket.getStatus() == TicketStatus.OPEN) {
            ticket.setStatus(TicketStatus.IN_PROGRESS);
        }
        dispatchChannelNotifications(ticket, "Assigned to support specialist " + ticket.getAssignedStaffName());
        return ticketRepository.save(ticket);
    }

    // #222 Reply to Ticket
    @Transactional
    public SupportTicketDetailResponse replyToTicket(Long ticketId, TicketReplyRequest req, String senderEmail, String senderRole) {
        SupportTicket ticket = findTicketOrThrow(ticketId);

        SupportTicketMessage msg = new SupportTicketMessage();
        msg.setTicketId(ticketId);
        msg.setSenderEmail(senderEmail);
        msg.setSenderRole(senderRole);
        msg.setMessage(req.getMessage());
        msg.setInternalNote(req.isInternalNote());
        messageRepository.save(msg);

        if (!req.isInternalNote()) {
            if ("CUSTOMER".equalsIgnoreCase(senderRole)) {
                if (ticket.getStatus() == TicketStatus.WAITING_FOR_CUSTOMER || ticket.getStatus() == TicketStatus.CLOSED) {
                    ticket.setStatus(TicketStatus.REOPENED);
                }
            } else {
                ticket.setStatus(TicketStatus.WAITING_FOR_CUSTOMER);
                dispatchChannelNotifications(ticket, "Support team replied to " + ticket.getTicketNumber());
            }
            ticketRepository.save(ticket);
        }

        return new SupportTicketDetailResponse(ticket, messageRepository.findByTicketIdOrderByCreatedAtAsc(ticketId));
    }

    // #223 Ticket Status
    @Transactional
    public SupportTicket updateStatus(Long ticketId, TicketStatus status) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        ticket.setStatus(status);
        if (status == TicketStatus.CLOSED || status == TicketStatus.RESOLVED) {
            ticket.setClosedAt(LocalDateTime.now());
            ticket.setResolvedAt(LocalDateTime.now());
        }
        dispatchChannelNotifications(ticket, "Ticket status changed to " + status.name());
        return ticketRepository.save(ticket);
    }

    // #224 Ticket History
    public List<SupportTicket> getMyTickets(String customerEmail) {
        return ticketRepository.findByCustomerEmailOrderByCreatedAtDesc(customerEmail);
    }

    public SupportTicketDetailResponse getTicketHistory(Long ticketId) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        List<SupportTicketMessage> messages = messageRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
        return new SupportTicketDetailResponse(ticket, messages);
    }

    // #225 Close Ticket
    @Transactional
    public SupportTicket closeTicket(Long ticketId, String closedByEmail) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        ticket.setStatus(TicketStatus.CLOSED);
        ticket.setClosedAt(LocalDateTime.now());
        dispatchChannelNotifications(ticket, "Ticket " + ticket.getTicketNumber() + " closed by " + closedByEmail);
        return ticketRepository.save(ticket);
    }

    // #226 Reopen Ticket
    @Transactional
    public SupportTicket reopenTicket(Long ticketId, String reason, String reopenedByEmail) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        ticket.setStatus(TicketStatus.REOPENED);
        ticket.setClosedAt(null);
        ticket.setReopenedCount((ticket.getReopenedCount() != null ? ticket.getReopenedCount() : 0) + 1);

        if (reason != null && !reason.isBlank()) {
            SupportTicketMessage msg = new SupportTicketMessage();
            msg.setTicketId(ticketId);
            msg.setSenderEmail(reopenedByEmail);
            msg.setSenderRole("CUSTOMER");
            msg.setMessage("Ticket reopened: " + reason);
            msg.setInternalNote(false);
            messageRepository.save(msg);
        }

        dispatchChannelNotifications(ticket, "Ticket " + ticket.getTicketNumber() + " reopened");
        return ticketRepository.save(ticket);
    }

    // #227 WhatsApp Support Updates
    @Transactional
    public SupportTicket toggleWhatsappUpdates(Long ticketId, boolean enabled) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        ticket.setWhatsappUpdatesEnabled(enabled);
        if (enabled) {
            dispatchChannelNotifications(ticket, "WhatsApp support alerts activated for " + ticket.getTicketNumber());
        }
        return ticketRepository.save(ticket);
    }

    // #228 Email Support Updates
    @Transactional
    public SupportTicket toggleEmailUpdates(Long ticketId, boolean enabled) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        ticket.setEmailUpdatesEnabled(enabled);
        if (enabled) {
            dispatchChannelNotifications(ticket, "Email support alerts activated for " + ticket.getTicketNumber());
        }
        return ticketRepository.save(ticket);
    }

    // #229 Customer Satisfaction Rating
    @Transactional
    public SupportTicket rateTicket(Long ticketId, TicketRatingRequest req) {
        SupportTicket ticket = findTicketOrThrow(ticketId);
        ticket.setSatisfactionRating(req.getRating());
        ticket.setSatisfactionFeedback(req.getFeedback());
        return ticketRepository.save(ticket);
    }

    // #230 FAQ Management
    public List<SupportFaq> getActiveFaqs(TicketCategory category) {
        if (category != null) {
            return faqRepository.findByCategoryAndActiveTrueOrderByDisplayOrderAsc(category);
        }
        return faqRepository.findByActiveTrueOrderByDisplayOrderAsc();
    }

    public List<SupportFaq> getAllFaqs() {
        return faqRepository.findAllByOrderByDisplayOrderAsc();
    }

    @Transactional
    public SupportFaq createFaq(SupportFaqRequest req) {
        SupportFaq faq = new SupportFaq();
        faq.setQuestion(req.getQuestion());
        faq.setAnswer(req.getAnswer());
        faq.setCategory(req.getCategory() != null ? req.getCategory() : TicketCategory.OTHER);
        faq.setDisplayOrder(req.getDisplayOrder() != null ? req.getDisplayOrder() : 1);
        faq.setActive(req.getActive() == null || req.getActive());
        return faqRepository.save(faq);
    }

    @Transactional
    public SupportFaq updateFaq(Long id, SupportFaqRequest req) {
        SupportFaq faq = faqRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("FAQ not found with id: " + id));
        faq.setQuestion(req.getQuestion());
        faq.setAnswer(req.getAnswer());
        if (req.getCategory() != null) faq.setCategory(req.getCategory());
        if (req.getDisplayOrder() != null) faq.setDisplayOrder(req.getDisplayOrder());
        if (req.getActive() != null) faq.setActive(req.getActive());
        return faqRepository.save(faq);
    }

    @Transactional
    public void deleteFaq(Long id) {
        if (!faqRepository.existsById(id)) {
            throw new IllegalArgumentException("FAQ not found with id: " + id);
        }
        faqRepository.deleteById(id);
    }

    // #231 Support Analytics
    public Map<String, Object> getSupportAnalytics() {
        List<SupportTicket> all = ticketRepository.findAll();

        Map<String, Long> byCategory = Arrays.stream(TicketCategory.values())
                .collect(Collectors.toMap(Enum::name, ticketRepository::countByCategory));

        Map<String, Long> byStatus = Arrays.stream(TicketStatus.values())
                .collect(Collectors.toMap(Enum::name, ticketRepository::countByStatus));

        double avgCsat = all.stream()
                .filter(t -> t.getSatisfactionRating() != null)
                .mapToInt(SupportTicket::getSatisfactionRating)
                .average()
                .orElse(0.0);

        long ratedCount = all.stream().filter(t -> t.getSatisfactionRating() != null).count();

        double avgResolutionMinutes = all.stream()
                .filter(t -> t.getCreatedAt() != null && t.getClosedAt() != null)
                .mapToLong(t -> Math.max(1, Duration.between(t.getCreatedAt(), t.getClosedAt()).toMinutes()))
                .average()
                .orElse(0.0);

        Map<String, Object> analytics = new LinkedHashMap<>();
        analytics.put("totalTickets", all.size());
        analytics.put("ticketsByCategory", byCategory);
        analytics.put("ticketsByStatus", byStatus);
        analytics.put("averageCsatScore", Math.round(avgCsat * 100.0) / 100.0);
        analytics.put("ratedTicketsCount", ratedCount);
        analytics.put("averageResolutionTimeMinutes", Math.round(avgResolutionMinutes * 100.0) / 100.0);
        analytics.put("whatsappOptInRatePercent", all.isEmpty() ? 0.0 :
                Math.round((all.stream().filter(SupportTicket::isWhatsappUpdatesEnabled).count() * 10000.0 / all.size())) / 100.0);
        analytics.put("emailOptInRatePercent", all.isEmpty() ? 0.0 :
                Math.round((all.stream().filter(SupportTicket::isEmailUpdatesEnabled).count() * 10000.0 / all.size())) / 100.0);
        return analytics;
    }

    private void dispatchChannelNotifications(SupportTicket ticket, String eventSummary) {
        StringBuilder log = new StringBuilder();
        if (ticket.isWhatsappUpdatesEnabled()) {
            log.append("[WHATSAPP_SENT to ").append(ticket.getCustomerEmail()).append(": ").append(eventSummary).append("] ");
        }
        if (ticket.isEmailUpdatesEnabled()) {
            log.append("[EMAIL_SENT to ").append(ticket.getCustomerEmail()).append(": ").append(eventSummary).append("]");
        }
        ticket.setLastNotificationLog(log.toString().trim());
    }

    private SupportTicket findTicketOrThrow(Long ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Support ticket not found with id: " + ticketId));
    }
}