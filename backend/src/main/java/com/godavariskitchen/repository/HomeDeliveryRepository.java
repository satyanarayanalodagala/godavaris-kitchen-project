package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.HomeDelivery;
import com.godavariskitchen.enums.DeliveryStatus;

@Repository
public interface HomeDeliveryRepository extends JpaRepository<HomeDelivery, Long> {

    Optional<HomeDelivery> findByTrackingNumber(String trackingNumber);

    Optional<HomeDelivery> findByOrderOnlineId(Long orderOnlineId);

    List<HomeDelivery> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<HomeDelivery> findByCustomerIdAndStatusOrderByCreatedAtDesc(Long customerId, DeliveryStatus status);

    List<HomeDelivery> findByDriverIdAndStatusInOrderByCreatedAtAsc(Long driverId, List<DeliveryStatus> statuses);

    List<HomeDelivery> findByStatusInOrderByCreatedAtAsc(List<DeliveryStatus> statuses);
}