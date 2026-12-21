
package com.godavariskitchen.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.ReviewLike;

public interface ReviewLikeRepository
        extends JpaRepository<ReviewLike, Long> {

    // Food review likes
    Optional<ReviewLike> findByMenuReviewIdAndCustomerId(
            Long menuReviewId,
            Long customerId);

    boolean existsByMenuReviewIdAndCustomerId(
            Long menuReviewId,
            Long customerId);

    long countByMenuReviewId(Long menuReviewId);

    void deleteByMenuReviewIdAndCustomerId(
            Long menuReviewId,
            Long customerId);


    // Restaurant review likes
    Optional<ReviewLike> findByRestaurantReviewIdAndCustomerId(
            Long restaurantReviewId,
            Long customerId);

    boolean existsByRestaurantReviewIdAndCustomerId(
            Long restaurantReviewId,
            Long customerId);

    long countByRestaurantReviewId(Long restaurantReviewId);

    void deleteByRestaurantReviewIdAndCustomerId(
            Long restaurantReviewId,
            Long customerId);
}
