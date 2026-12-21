package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.CreateSupportTicketRequest;
import com.godavariskitchen.dto.request.TicketRatingRequest;
import com.godavariskitchen.dto.request.TicketReplyRequest;
import com.godavariskitchen.dto.response.ApiResponse;
import com.godavariskitchen.dto.response.SupportTicketDetailResponse;
import com.godavariskitchen.dto.response.TicketCategoryResponse;
import com.godavariskitchen.entity.SupportFaq;
import com.godavariskitchen.entity.SupportTicket;
import com.godavariskitchen.enums.TicketCategory;
import com.godavariskitchen.service.SupportCenterService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/support")
public class SupportCenterController {

    private final SupportCenterService supportService;

    public SupportCenterController(SupportCenterService supportService) {
        this.supportService = supportService;
    }

    // #219 Ticket Categories (Public)
    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<TicketCategoryResponse>>> getCategories() {
        return ResponseEntity.ok(ApiResponse.success(
                "Ticket categories fetched successfully",
                supportService.getTicketCategories()));
    }

    // #230 Active FAQs (Public)
    @GetMapping("/faqs/active")
    public ResponseEntity<ApiResponse<List<SupportFaq>>> getActiveFaqs(
            @RequestParam(required = false) TicketCategory category) {
        return ResponseEntity.ok(ApiResponse.success(
                "Active FAQs fetched successfully",
                supportService.getActiveFaqs(category)));
    }

    // #218 Ticket Creation
    @PostMapping("/tickets")
    public ResponseEntity<ApiResponse<SupportTicketDetailResponse>> createTicket(
            @Valid @RequestBody CreateSupportTicketRequest request,
            Authentication authentication) {
        SupportTicketDetailResponse created = supportService.createTicket(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Support ticket created successfully", created));
    }

    // #224 Ticket History (My Tickets List)
    @GetMapping("/tickets/my")
    public ResponseEntity<ApiResponse<List<SupportTicket>>> getMyTickets(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Customer ticket history fetched successfully",
                supportService.getMyTickets(authentication.getName())));
    }

    // #224 Ticket History (Single Ticket + Full Thread)
    @GetMapping("/tickets/{id}")
    public ResponseEntity<ApiResponse<SupportTicketDetailResponse>> getTicketHistory(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(
                "Ticket details and history fetched successfully",
                supportService.getTicketHistory(id)));
    }

    // #222 Reply to Ticket (Customer)
    @PostMapping("/tickets/{id}/reply")
    public ResponseEntity<ApiResponse<SupportTicketDetailResponse>> replyToTicket(
            @PathVariable Long id,
            @Valid @RequestBody TicketReplyRequest request,
            Authentication authentication) {
        request.setInternalNote(false);
        return ResponseEntity.ok(ApiResponse.success(
                "Reply added to ticket successfully",
                supportService.replyToTicket(id, request, authentication.getName(), "CUSTOMER")));
    }

    // #226 Reopen Ticket
    @PatchMapping("/tickets/{id}/reopen")
    public ResponseEntity<ApiResponse<SupportTicket>> reopenTicket(
            @PathVariable Long id,
            @RequestParam(required = false) String reason,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Support ticket reopened successfully",
                supportService.reopenTicket(id, reason, authentication.getName())));
    }

    // #227 WhatsApp Support Updates
    @PatchMapping("/tickets/{id}/whatsapp-updates")
    public ResponseEntity<ApiResponse<SupportTicket>> toggleWhatsappUpdates(
            @PathVariable Long id,
            @RequestParam boolean enabled) {
        return ResponseEntity.ok(ApiResponse.success(
                "WhatsApp support updates preference updated",
                supportService.toggleWhatsappUpdates(id, enabled)));
    }

    // #228 Email Support Updates
    @PatchMapping("/tickets/{id}/email-updates")
    public ResponseEntity<ApiResponse<SupportTicket>> toggleEmailUpdates(
            @PathVariable Long id,
            @RequestParam boolean enabled) {
        return ResponseEntity.ok(ApiResponse.success(
                "Email support updates preference updated",
                supportService.toggleEmailUpdates(id, enabled)));
    }

    // #229 Customer Satisfaction Rating
    @PostMapping("/tickets/{id}/rating")
    public ResponseEntity<ApiResponse<SupportTicket>> rateTicket(
            @PathVariable Long id,
            @Valid @RequestBody TicketRatingRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Customer satisfaction rating submitted successfully",
                supportService.rateTicket(id, request)));
    }
}