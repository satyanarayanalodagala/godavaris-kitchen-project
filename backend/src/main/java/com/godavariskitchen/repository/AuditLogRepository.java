package com.godavariskitchen.repository;

import com.godavariskitchen.entity.AuditLog;
import com.godavariskitchen.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository
        extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findByUserOrderByCreatedAtDesc(
            User user,
            Pageable pageable
    );

    Page<AuditLog> findByActionOrderByCreatedAtDesc(
            String action,
            Pageable pageable
    );

    Page<AuditLog> findByEntityTypeOrderByCreatedAtDesc(
            String entityType,
            Pageable pageable
    );

    Page<AuditLog> findByStatusOrderByCreatedAtDesc(
            String status,
            Pageable pageable
    );

    List<AuditLog> findTop10ByUserOrderByCreatedAtDesc(
            User user
    );
}