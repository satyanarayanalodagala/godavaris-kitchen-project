package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.KitchenOrderTimeline;

@Repository
public interface KitchenOrderTimelineRepository extends JpaRepository<KitchenOrderTimeline, Long> {

    List<KitchenOrderTimeline> findByKitchenTicketIdOrderByEventTimeAsc(Long kitchenTicketId);
}