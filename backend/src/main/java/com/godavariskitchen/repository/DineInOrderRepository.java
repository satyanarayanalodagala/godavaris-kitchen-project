package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.DineInOrder;
import com.godavariskitchen.enums.DineInOrderStatus;

@Repository
public interface DineInOrderRepository extends JpaRepository<DineInOrder, Long> {

    List<DineInOrder> findByStatusInOrderByCreatedAtAsc(List<DineInOrderStatus> statuses);

    List<DineInOrder> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<DineInOrder> findByTableIdAndStatusNotInOrderByCreatedAtAsc(Long tableId, List<DineInOrderStatus> excludedStatuses);

    List<DineInOrder> findByReservationIdOrderByCreatedAtDesc(Long reservationId);
}