package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.SupportFaq;
import com.godavariskitchen.enums.TicketCategory;

public interface SupportFaqRepository extends JpaRepository<SupportFaq, Long> {
    List<SupportFaq> findByActiveTrueOrderByDisplayOrderAsc();
    List<SupportFaq> findByCategoryAndActiveTrueOrderByDisplayOrderAsc(TicketCategory category);
    List<SupportFaq> findAllByOrderByDisplayOrderAsc();
}