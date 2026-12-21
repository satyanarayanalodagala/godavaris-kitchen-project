package com.godavariskitchen.repository;

import com.godavariskitchen.entity.AdminNotificationBroadcast;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AdminNotificationBroadcastRepository extends JpaRepository<AdminNotificationBroadcast, Long> {
    List<AdminNotificationBroadcast> findAllByOrderBySentAtDesc();
}