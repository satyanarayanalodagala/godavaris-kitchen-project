package com.godavariskitchen.repository;

import com.godavariskitchen.entity.AdminAnnouncement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AdminAnnouncementRepository extends JpaRepository<AdminAnnouncement, Long> {
    List<AdminAnnouncement> findAllByOrderByCreatedAtDesc();
    List<AdminAnnouncement> findByActiveTrueOrderByCreatedAtDesc();
}