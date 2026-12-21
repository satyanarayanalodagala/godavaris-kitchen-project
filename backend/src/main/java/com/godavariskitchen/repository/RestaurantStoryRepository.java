
package com.godavariskitchen.repository;

import com.godavariskitchen.entity.RestaurantStory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RestaurantStoryRepository
        extends JpaRepository<RestaurantStory, Long> {

    List<RestaurantStory> findByActiveTrue();

    List<RestaurantStory> findByActiveTrueOrderByCreatedAtDesc();
}
