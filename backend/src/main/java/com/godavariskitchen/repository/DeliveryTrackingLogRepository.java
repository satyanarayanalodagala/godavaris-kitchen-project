package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.DeliveryTrackingLog;

@Repository
public interface DeliveryTrackingLogRepository extends JpaRepository<DeliveryTrackingLog, Long> {

    List<DeliveryTrackingLog> findByDeliveryAssignmentIdOrderByEventTimeAsc(Long deliveryAssignmentId);
}