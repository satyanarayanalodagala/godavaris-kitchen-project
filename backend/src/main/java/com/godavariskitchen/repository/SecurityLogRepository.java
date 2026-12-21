package com.godavariskitchen.repository;

import com.godavariskitchen.entity.SecurityLog;
import com.godavariskitchen.enums.SecurityEventType;
import com.godavariskitchen.enums.SecuritySeverity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SecurityLogRepository extends JpaRepository<SecurityLog, Long> {
    List<SecurityLog> findAllByOrderByOccurredAtDesc();
    List<SecurityLog> findBySeverityOrderByOccurredAtDesc(SecuritySeverity severity);
    List<SecurityLog> findByEventTypeOrderByOccurredAtDesc(SecurityEventType eventType);
}