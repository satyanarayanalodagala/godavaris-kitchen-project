
package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.ReviewImage;

public interface ReviewImageRepository
        extends JpaRepository<ReviewImage, Long> {

    List<ReviewImage> findByMenuReviewId(Long menuReviewId);

    List<ReviewImage> findByRestaurantReviewId(Long restaurantReviewId);

    long countByMenuReviewId(Long menuReviewId);

    long countByRestaurantReviewId(Long restaurantReviewId);

    void deleteByMenuReviewId(Long menuReviewId);

    void deleteByRestaurantReviewId(Long restaurantReviewId);
}
