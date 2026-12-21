
package com.godavariskitchen.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import com.godavariskitchen.dto.request.RestaurantReviewRequest;
import com.godavariskitchen.dto.request.ReviewReplyRequest;
import com.godavariskitchen.dto.request.ReviewReportRequest;

import com.godavariskitchen.dto.response.RestaurantReviewResponse;
import com.godavariskitchen.dto.response.ReviewImageResponse;
import com.godavariskitchen.dto.response.ReviewReplyResponse;
import com.godavariskitchen.dto.response.ReviewLikeResponse;
import com.godavariskitchen.dto.response.ReviewReportResponse;

import com.godavariskitchen.enums.ReviewStatus;
import com.godavariskitchen.enums.ReviewReportStatus;

public interface ReviewService {

    // 1. Restaurant ratings

    RestaurantReviewResponse submitRestaurantReview(
            Long customerId,
            RestaurantReviewRequest request);

    RestaurantReviewResponse updateRestaurantReview(
            Long reviewId,
            Long customerId,
            RestaurantReviewRequest request);

    Page<RestaurantReviewResponse> getRestaurantReviews(
            ReviewStatus status,
            Pageable pageable);


    // 2. Review images

    List<ReviewImageResponse> uploadMenuReviewImages(
            Long menuReviewId,
            Long customerId,
            List<MultipartFile> images);

    List<ReviewImageResponse> uploadRestaurantReviewImages(
            Long restaurantReviewId,
            Long customerId,
            List<MultipartFile> images);

    void deleteReviewImage(Long imageId, Long customerId);


    // 3. Manager replies

    ReviewReplyResponse addMenuReviewReply(
            Long menuReviewId,
            Long managerId,
            ReviewReplyRequest request);

    ReviewReplyResponse addRestaurantReviewReply(
            Long restaurantReviewId,
            Long managerId,
            ReviewReplyRequest request);

    ReviewReplyResponse updateManagerReply(
            Long replyId,
            Long managerId,
            ReviewReplyRequest request);


    // 4. Review likes

    ReviewLikeResponse likeMenuReview(
            Long menuReviewId,
            Long customerId);

    ReviewLikeResponse unlikeMenuReview(
            Long menuReviewId,
            Long customerId);

    ReviewLikeResponse likeRestaurantReview(
            Long restaurantReviewId,
            Long customerId);

    ReviewLikeResponse unlikeRestaurantReview(
            Long restaurantReviewId,
            Long customerId);


    // 5. Review reports

    ReviewReportResponse reportMenuReview(
            Long menuReviewId,
            Long reporterId,
            ReviewReportRequest request);

    ReviewReportResponse reportRestaurantReview(
            Long restaurantReviewId,
            Long reporterId,
            ReviewReportRequest request);

    ReviewReportResponse updateReportStatus(
            Long reportId,
            Long managerId,
            ReviewReportStatus status);


    // 6. Review moderation

    RestaurantReviewResponse updateReviewStatus(
            Long reviewId,
            ReviewStatus status);


    // 7. Review history

    Page<RestaurantReviewResponse> getCustomerReviewHistory(
            Long customerId,
            Pageable pageable);


    // 8. Recent reviews

    Page<RestaurantReviewResponse> getRecentReviews(
            Pageable pageable);


    // 9. Average rating

    Double getAverageRestaurantRating();


    // 10. Review analytics

    long getTotalRestaurantReviews();

    long getReviewCountByStatus(ReviewStatus status);
}
