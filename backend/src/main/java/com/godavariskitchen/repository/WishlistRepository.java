package com.godavariskitchen.repository;

import com.godavariskitchen.entity.User;
import com.godavariskitchen.entity.Wishlist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WishlistRepository
        extends JpaRepository<Wishlist, Long> {

    // ==========================================
    // GET CUSTOMER WISHLIST
    // ==========================================

    List<Wishlist> findByUserAndActiveTrue(User user);

    // ==========================================
    // GET SINGLE WISHLIST ITEM
    // ==========================================

    Optional<Wishlist> findByIdAndUserAndActiveTrue(
            Long id,
            User user
    );

    // ==========================================
    // CHECK IF MENU ITEM IS ALREADY WISHLISTED
    // ==========================================

    boolean existsByUserAndMenuIdAndActiveTrue(
            User user,
            Long menuId
    );

    // ==========================================
    // FIND EXISTING ITEM INCLUDING INACTIVE
    // ==========================================

    Optional<Wishlist> findByUserAndMenuId(
            User user,
            Long menuId
    );
}