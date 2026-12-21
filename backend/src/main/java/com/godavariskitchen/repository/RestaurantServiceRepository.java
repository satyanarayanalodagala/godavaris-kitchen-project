
package com.godavariskitchen.repository;

import com.godavariskitchen.entity.RestaurantService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RestaurantServiceRepository
        extends JpaRepository<RestaurantService, Long> {

    List<RestaurantService> findByActiveTrue();

    List<RestaurantService> findByActiveTrueOrderByCreatedAtDesc();
}
