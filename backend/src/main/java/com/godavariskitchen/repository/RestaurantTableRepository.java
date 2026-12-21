package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.RestaurantTable;
import com.godavariskitchen.enums.TableStatus;

@Repository
public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {

    Optional<RestaurantTable> findByTableNumberIgnoreCase(String tableNumber);

    boolean existsByTableNumberIgnoreCase(String tableNumber);

    List<RestaurantTable> findByActiveTrue();

    List<RestaurantTable> findByActiveTrueAndStatus(TableStatus status);

    List<RestaurantTable> findByActiveTrueAndCapacityGreaterThanEqual(Integer capacity);

    List<RestaurantTable> findByActiveTrueAndStatusAndCapacityGreaterThanEqual(TableStatus status, Integer capacity);
}