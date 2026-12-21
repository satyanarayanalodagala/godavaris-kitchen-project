package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.FaqItem;

public interface FaqItemRepository extends JpaRepository<FaqItem, Long> {

    List<FaqItem> findAllByOrderByDisplayOrderAscIdAsc();

    List<FaqItem> findByActiveTrueOrderByDisplayOrderAscIdAsc();

    List<FaqItem> findByActiveTrueAndCategoryIgnoreCaseOrderByDisplayOrderAscIdAsc(String category);
}