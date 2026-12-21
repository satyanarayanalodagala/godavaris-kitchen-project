package com.godavariskitchen.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.KitchenQueueConfig;

@Repository
public interface KitchenQueueConfigRepository extends JpaRepository<KitchenQueueConfig, Long> {
}