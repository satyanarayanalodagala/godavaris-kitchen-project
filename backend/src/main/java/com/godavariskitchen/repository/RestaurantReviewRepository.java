
package com.godavariskitchen.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.godavariskitchen.entity.RestaurantReview;
import com.godavariskitchen.enums.ReviewStatus;

public interface RestaurantReviewRepository
        extends JpaRepository<RestaurantReview, Long> {

    Optional<RestaurantReview> findByCustomerId(Long customerId);

    boolean existsByCustomerId(Long customerId);

    Page<RestaurantReview> findByCustomerId(
            Long customerId,
            Pageable pageable);

    Page<RestaurantReview> findByStatus(
            ReviewStatus status,
            Pageable pageable);

    Page<RestaurantReview> findByStatusOrderByCreatedAtDesc(
            ReviewStatus status,
            Pageable pageable);

    @Query("""
        SELECT AVG(r.rating)
        FROM RestaurantReview r
        WHERE r.status = :status
    """)
    Double findAverageRatingByStatus(
            @Param("status") ReviewStatus status);

    long countByStatus(ReviewStatus status);
}
