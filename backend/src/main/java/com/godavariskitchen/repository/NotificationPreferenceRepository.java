package com.godavariskitchen.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.NotificationPreference;

@Repository
public interface NotificationPreferenceRepository
        extends JpaRepository<NotificationPreference, Long> {

    // ==========================================
    // FIND PREFERENCES BY CUSTOMER
    // ==========================================

    Optional<NotificationPreference> findByCustomerId(
            Long customerId
    );

    // ==========================================
    // CHECK CUSTOMER PREFERENCE EXISTS
    // ==========================================

    boolean existsByCustomerId(
            Long customerId
    );

    // ==========================================
    // DELETE CUSTOMER PREFERENCES
    // ==========================================

    void deleteByCustomerId(
            Long customerId
    );
}