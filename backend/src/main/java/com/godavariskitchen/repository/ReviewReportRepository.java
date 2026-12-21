
package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.ReviewReport;
import com.godavariskitchen.enums.ReviewReportStatus;

public interface ReviewReportRepository
        extends JpaRepository<ReviewReport, Long> {

    // Food review reports
    boolean existsByMenuReviewIdAndReporterId(
            Long menuReviewId,
            Long reporterId);

    List<ReviewReport> findByMenuReviewId(Long menuReviewId);


    // Restaurant review reports
    boolean existsByRestaurantReviewIdAndReporterId(
            Long restaurantReviewId,
            Long reporterId);

    List<ReviewReport> findByRestaurantReviewId(Long restaurantReviewId);


    // Report moderation
    Page<ReviewReport> findByStatus(
            ReviewReportStatus status,
            Pageable pageable);

    long countByStatus(ReviewReportStatus status);


    // Find individual reports
    Optional<ReviewReport> findByIdAndReporterId(
            Long reportId,
            Long reporterId);
}
