
package com.godavariskitchen.repository;

import com.godavariskitchen.entity.AboutRestaurant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AboutRestaurantRepository
        extends JpaRepository<AboutRestaurant, Long> {

    List<AboutRestaurant> findByActiveTrue();

    List<AboutRestaurant> findByActiveTrueOrderByCreatedAtDesc();
}
