
package com.godavariskitchen.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.ReviewReply;

public interface ReviewReplyRepository
        extends JpaRepository<ReviewReply, Long> {

    Optional<ReviewReply> findByMenuReviewId(Long menuReviewId);

    Optional<ReviewReply> findByRestaurantReviewId(
            Long restaurantReviewId);

    boolean existsByMenuReviewId(Long menuReviewId);

    boolean existsByRestaurantReviewId(Long restaurantReviewId);
}
