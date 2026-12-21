package com.godavariskitchen.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.KitchenTicket;
import com.godavariskitchen.enums.KitchenOrderStatus;
import com.godavariskitchen.enums.KitchenStation;

@Repository
public interface KitchenTicketRepository extends JpaRepository<KitchenTicket, Long> {

    Optional<KitchenTicket> findByKotNumber(String kotNumber);

    List<KitchenTicket> findByStatusOrderByQueuePositionAscCreatedAtAsc(KitchenOrderStatus status);

    List<KitchenTicket> findByStatusInOrderByQueuePositionAscCreatedAtAsc(Collection<KitchenOrderStatus> statuses);

    List<KitchenTicket> findByStationAndStatusInOrderByQueuePositionAscCreatedAtAsc(
            KitchenStation station, Collection<KitchenOrderStatus> statuses);

    List<KitchenTicket> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);

    long countByStatus(KitchenOrderStatus status);

    long countByStatusIn(Collection<KitchenOrderStatus> statuses);
}