package com.godavariskitchen.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.CustomerNotification;
import com.godavariskitchen.enums.NotificationCategory;

@Repository
public interface CustomerNotificationRepository extends JpaRepository<CustomerNotification, Long> {

    List<CustomerNotification> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<CustomerNotification> findByCustomerIdAndReadFalseOrderByCreatedAtDesc(Long customerId);

    List<CustomerNotification> findByCustomerIdAndCategoryOrderByCreatedAtDesc(
            Long customerId,
            NotificationCategory category);

    long countByCustomerIdAndReadFalse(Long customerId);

    Optional<CustomerNotification> findByIdAndCustomerId(Long id, Long customerId);

    @Modifying
    @Query("UPDATE CustomerNotification n SET n.read = true, n.readAt = :readAt WHERE n.customerId = :customerId AND n.read = false")
    int markAllAsReadByCustomerId(@Param("customerId") Long customerId, @Param("readAt") LocalDateTime readAt);
}