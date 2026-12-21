package com.godavariskitchen.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.TableWaitlist;
import com.godavariskitchen.enums.WaitlistStatus;

@Repository
public interface TableWaitlistRepository extends JpaRepository<TableWaitlist, Long> {

    List<TableWaitlist> findByCustomerIdOrderByRequestedDateDesc(Long customerId);

    List<TableWaitlist> findByRequestedDateAndStatusOrderByCreatedAtAsc(LocalDate requestedDate, WaitlistStatus status);

    List<TableWaitlist> findByStatusOrderByCreatedAtAsc(WaitlistStatus status);

    @Query("SELECT COUNT(w) FROM TableWaitlist w WHERE w.requestedDate = :date " +
           "AND w.status = 'WAITING' AND w.createdAt < :createdAt")
    int countPriorWaiters(@Param("date") LocalDate date, @Param("createdAt") java.time.LocalDateTime createdAt);
}