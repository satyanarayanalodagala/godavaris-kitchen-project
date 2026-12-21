package com.godavariskitchen.controller;

import com.godavariskitchen.dto.response.AuditLogResponse;
import com.godavariskitchen.service.AuditLogService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    // =========================================================
    // GET CURRENT CUSTOMER AUDIT LOGS
    // =========================================================

    @GetMapping
    public ResponseEntity<Page<AuditLogResponse>> getMyAuditLogs(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        // -----------------------------------------------------
        // VALIDATE PAGE NUMBER
        // -----------------------------------------------------

        if (page < 0) {
            page = 0;
        }

        // -----------------------------------------------------
        // VALIDATE PAGE SIZE
        // -----------------------------------------------------

        if (size < 1) {
            size = 10;
        }

        if (size > 100) {
            size = 100;
        }

        // -----------------------------------------------------
        // CREATE PAGINATION
        // -----------------------------------------------------

        Pageable pageable =
                PageRequest.of(
                        page,
                        size,
                        Sort.by(
                                Sort.Direction.DESC,
                                "createdAt"
                        )
                );

        // -----------------------------------------------------
        // GET CURRENT AUTHENTICATED USER
        // -----------------------------------------------------

        String email =
                authentication.getName();

        // -----------------------------------------------------
        // GET USER AUDIT LOGS
        // -----------------------------------------------------

        Page<AuditLogResponse> auditLogs =
                auditLogService.getUserAuditLogs(
                        email,
                        pageable
                );

        // -----------------------------------------------------
        // RESPONSE
        // -----------------------------------------------------

        return ResponseEntity.ok(auditLogs);
    }
}