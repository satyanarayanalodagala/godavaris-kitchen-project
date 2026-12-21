package com.godavariskitchen.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.DeliveryAssignment;
import com.godavariskitchen.enums.DeliveryAssignmentStatus;

@Repository
public interface DeliveryAssignmentRepository extends JpaRepository<DeliveryAssignment, Long> {

    Optional<DeliveryAssignment> findByDeliveryCodeIgnoreCase(String deliveryCode);

    List<DeliveryAssignment> findByDeliveryPartnerIdAndStatusInOrderByAssignedAtDesc(
            Long partnerId, List<DeliveryAssignmentStatus> statuses);

    List<DeliveryAssignment> findByDeliveryPartnerIdOrderByAssignedAtDesc(Long partnerId);

    List<DeliveryAssignment> findByDeliveryPartnerIdAndStatusOrderByDeliveredAtDesc(
            Long partnerId, DeliveryAssignmentStatus status);

    List<DeliveryAssignment> findByDeliveryPartnerIdAndStatusAndDeliveredAtBetweenOrderByDeliveredAtDesc(
            Long partnerId, DeliveryAssignmentStatus status, LocalDateTime start, LocalDateTime end);

    List<DeliveryAssignment> findByReferenceOrderIdOrderByAssignedAtDesc(Long referenceOrderId);

    long countByDeliveryPartnerIdAndStatus(Long partnerId, DeliveryAssignmentStatus status);
}