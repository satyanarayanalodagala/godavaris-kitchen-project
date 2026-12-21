package com.godavariskitchen.repository;

import com.godavariskitchen.entity.FavouriteFood;
import com.godavariskitchen.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavouriteFoodRepository
        extends JpaRepository<FavouriteFood, Long> {

    // ==========================================
    // FIND CUSTOMER'S FAVOURITE FOODS
    // ==========================================

    List<FavouriteFood> findByUserAndActiveTrue(
            User user
    );

    // ==========================================
    // FIND SPECIFIC FAVOURITE FOOD
    // ==========================================

    Optional<FavouriteFood> findByIdAndUserAndActiveTrue(
            Long id,
            User user
    );

    // ==========================================
    // CHECK EXISTING FAVOURITE
    // INCLUDING SOFT-DELETED RECORDS
    // ==========================================

    Optional<FavouriteFood> findByUserAndMenuId(
            User user,
            Long menuId
    );
}