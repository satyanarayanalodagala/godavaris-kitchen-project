package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.DeliveryTimelineEvent;

@Repository
public interface DeliveryTimelineEventRepository extends JpaRepository<DeliveryTimelineEvent, Long> {

    List<DeliveryTimelineEvent> findByDeliveryIdOrderByEventTimeAsc(Long deliveryId);
}