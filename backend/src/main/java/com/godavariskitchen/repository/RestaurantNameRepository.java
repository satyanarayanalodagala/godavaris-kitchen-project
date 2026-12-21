package com.godavariskitchen.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.RestaurantName;

@Repository
public interface RestaurantNameRepository
        extends JpaRepository<RestaurantName, Long> {

    Optional<RestaurantName> findByActiveTrue();
}