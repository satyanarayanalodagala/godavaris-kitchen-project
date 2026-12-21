
package com.godavariskitchen.service;

import com.godavariskitchen.dto.response.AuditLogResponse;
import com.godavariskitchen.entity.User;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AuditLogService {

    void log(
            User user,
            String action,
            String entityType,
            String entityId,
            String description,
            String ipAddress,
            String userAgent,
            String status
    );

    void log(
            String action,
            String entityType,
            String entityId,
            String description,
            String ipAddress,
            String userAgent,
            String status
    );

    Page<AuditLogResponse> getUserAuditLogs(
            String email,
            Pageable pageable
    );
}
