
package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.MenuReview;

@Repository
public interface MenuReviewRepository
        extends JpaRepository<MenuReview, Long> {

    // Check whether a customer has already reviewed a menu item
    Optional<MenuReview> findByMenuIdAndCustomerId(
            Long menuId,
            Long customerId
    );

    // Get all reviews for a menu item, newest first
    List<MenuReview> findByMenuIdOrderByCreatedAtDesc(
            Long menuId
    );

    // Get average rating and review count for every menu item
    @Query("""
            SELECT r.menu.id, AVG(r.rating), COUNT(r.id)
            FROM MenuReview r
            GROUP BY r.menu.id
            """)
    List<Object[]> findAverageRatingsForAllMenuItems();

    // Get average rating for a particular menu item
    @Query("""
            SELECT AVG(r.rating)
            FROM MenuReview r
            WHERE r.menu.id = :menuId
            """)
    Double findAverageRatingByMenuId(
            @Param("menuId") Long menuId
    );

    // Count reviews for a particular menu item
    long countByMenuId(Long menuId);
}
