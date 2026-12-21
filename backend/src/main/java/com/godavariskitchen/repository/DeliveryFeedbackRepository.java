package com.godavariskitchen.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.DeliveryFeedback;

@Repository
public interface DeliveryFeedbackRepository extends JpaRepository<DeliveryFeedback, Long> {

    Optional<DeliveryFeedback> findByDeliveryId(Long deliveryId);

    boolean existsByDeliveryId(Long deliveryId);
}