package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.AssignTicketRequest;
import com.godavariskitchen.dto.request.SupportFaqRequest;
import com.godavariskitchen.dto.request.TicketReplyRequest;
import com.godavariskitchen.dto.response.ApiResponse;
import com.godavariskitchen.dto.response.SupportTicketDetailResponse;
import com.godavariskitchen.entity.SupportFaq;
import com.godavariskitchen.entity.SupportTicket;
import com.godavariskitchen.enums.TicketCategory;
import com.godavariskitchen.enums.TicketPriority;
import com.godavariskitchen.enums.TicketStatus;
import com.godavariskitchen.service.SupportCenterService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/support")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class AdminSupportCenterController {

    private final SupportCenterService supportService;

    public AdminSupportCenterController(SupportCenterService supportService) {
        this.supportService = supportService;
    }

    // #217 Support Dashboard
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Object>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.success(
                "Support dashboard fetched successfully",
                supportService.getSupportDashboard()));
    }

    // List all tickets with optional filters
    @GetMapping("/tickets")
    public ResponseEntity<ApiResponse<List<SupportTicket>>> getAllTickets(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketCategory category,
            @RequestParam(required = false) TicketPriority priority) {
        return ResponseEntity.ok(ApiResponse.success(
                "Support tickets fetched successfully",
                supportService.getAllTickets(status, category, priority)));
    }

    // #220 Ticket Priority
    @PatchMapping("/tickets/{id}/priority")
    public ResponseEntity<ApiResponse<SupportTicket>> updatePriority(
            @PathVariable Long id,
            @RequestParam TicketPriority priority) {
        return ResponseEntity.ok(ApiResponse.success(
                "Ticket priority updated successfully",
                supportService.updatePriority(id, priority)));
    }

    // #221 Assign Support Staff
    @PatchMapping("/tickets/{id}/assign")
    public ResponseEntity<ApiResponse<SupportTicket>> assignStaff(
            @PathVariable Long id,
            @Valid @RequestBody AssignTicketRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Support staff assigned successfully",
                supportService.assignStaff(id, request)));
    }

    // #222 Reply to Ticket (Staff / Internal Note)
    @PostMapping("/tickets/{id}/reply")
    public ResponseEntity<ApiResponse<SupportTicketDetailResponse>> replyToTicket(
            @PathVariable Long id,
            @Valid @RequestBody TicketReplyRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Staff reply added to ticket successfully",
                supportService.replyToTicket(id, request, authentication.getName(), "SUPPORT_STAFF")));
    }

    // #223 Ticket Status
    @PatchMapping("/tickets/{id}/status")
    public ResponseEntity<ApiResponse<SupportTicket>> updateStatus(
            @PathVariable Long id,
            @RequestParam TicketStatus status) {
        return ResponseEntity.ok(ApiResponse.success(
                "Ticket status updated successfully",
                supportService.updateStatus(id, status)));
    }

    // #225 Close Ticket
    @PatchMapping("/tickets/{id}/close")
    public ResponseEntity<ApiResponse<SupportTicket>> closeTicket(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                "Ticket closed successfully",
                supportService.closeTicket(id, authentication.getName())));
    }

    // #230 FAQ Management (Admin list, create, update, delete)
    @GetMapping("/faqs")
    public ResponseEntity<ApiResponse<List<SupportFaq>>> getAllFaqs() {
        return ResponseEntity.ok(ApiResponse.success(
                "All FAQs fetched successfully",
                supportService.getAllFaqs()));
    }

    @PostMapping("/faqs")
    public ResponseEntity<ApiResponse<SupportFaq>> createFaq(@Valid @RequestBody SupportFaqRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("FAQ created successfully", supportService.createFaq(request)));
    }

    @PutMapping("/faqs/{id}")
    public ResponseEntity<ApiResponse<SupportFaq>> updateFaq(
            @PathVariable Long id,
            @Valid @RequestBody SupportFaqRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "FAQ updated successfully",
                supportService.updateFaq(id, request)));
    }

    @DeleteMapping("/faqs/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteFaq(@PathVariable Long id) {
        supportService.deleteFaq(id);
        return ResponseEntity.ok(ApiResponse.success("FAQ deleted successfully", null));
    }

    // #231 Support Analytics
    @GetMapping("/analytics")
    public ResponseEntity<ApiResponse<Object>> getAnalytics() {
        return ResponseEntity.ok(ApiResponse.success(
                "Support analytics fetched successfully",
                supportService.getSupportAnalytics()));
    }
}