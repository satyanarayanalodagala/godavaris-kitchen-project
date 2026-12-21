
package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.response.AuditLogResponse;
import com.godavariskitchen.entity.AuditLog;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.repository.AuditLogRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.AuditLogService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    // =========================================================
    // LOG AUDIT EVENT — AUTHENTICATED USER
    // =========================================================

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(
            User user,
            String action,
            String entityType,
            String entityId,
            String description,
            String ipAddress,
            String userAgent,
            String status) {

        AuditLog auditLog = AuditLog.builder()
                .user(user)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .description(description)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .status(status)
                .createdAt(LocalDateTime.now())
                .build();

        auditLogRepository.save(auditLog);
    }

    // =========================================================
    // LOG AUDIT EVENT — NO AUTHENTICATED USER
    // =========================================================

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(
            String action,
            String entityType,
            String entityId,
            String description,
            String ipAddress,
            String userAgent,
            String status) {

        AuditLog auditLog = AuditLog.builder()
                .user(null)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .description(description)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .status(status)
                .createdAt(LocalDateTime.now())
                .build();

        auditLogRepository.save(auditLog);
    }

    // =========================================================
    // GET USER AUDIT LOGS
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getUserAuditLogs(
            String email,
            Pageable pageable) {

        User user = userRepository.findByEmail(
                email.trim().toLowerCase()
        ).orElseThrow(() ->
                new IllegalArgumentException("User not found")
        );

        return auditLogRepository
                .findByUserOrderByCreatedAtDesc(user, pageable)
                .map(this::mapToResponse);
    }

    // =========================================================
    // ENTITY → RESPONSE
    // =========================================================

    private AuditLogResponse mapToResponse(AuditLog auditLog) {

        Long entityId = null;

        if (auditLog.getEntityId() != null
                && !auditLog.getEntityId().isBlank()) {

            try {
                entityId = Long.valueOf(auditLog.getEntityId());
            } catch (NumberFormatException exception) {
                entityId = null;
            }
        }

        return AuditLogResponse.builder()
                .id(auditLog.getId())
                .userId(
                        auditLog.getUser() != null
                                ? auditLog.getUser().getId()
                                : null
                )
                .userEmail(
                        auditLog.getUser() != null
                                ? auditLog.getUser().getEmail()
                                : null
                )
                .action(auditLog.getAction())
                .entityType(auditLog.getEntityType())
                .entityId(entityId)
                .description(auditLog.getDescription())
                .ipAddress(auditLog.getIpAddress())
                .userAgent(auditLog.getUserAgent())
                .status(auditLog.getStatus())
                .createdAt(auditLog.getCreatedAt())
                .build();
    }
}
