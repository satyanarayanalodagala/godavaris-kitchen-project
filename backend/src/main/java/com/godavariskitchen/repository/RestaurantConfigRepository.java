package com.godavariskitchen.repository;

import com.godavariskitchen.entity.RestaurantConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RestaurantConfigRepository extends JpaRepository<RestaurantConfig, Long> {
    Optional<RestaurantConfig> findTopByOrderByIdAsc();
}