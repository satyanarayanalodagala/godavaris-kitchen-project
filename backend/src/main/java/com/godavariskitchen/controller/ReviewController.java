
package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.godavariskitchen.dto.request.RestaurantReviewRequest;
import com.godavariskitchen.dto.request.ReviewReplyRequest;
import com.godavariskitchen.dto.request.ReviewReportRequest;

import com.godavariskitchen.dto.response.RestaurantReviewResponse;
import com.godavariskitchen.dto.response.ReviewImageResponse;
import com.godavariskitchen.dto.response.ReviewReplyResponse;
import com.godavariskitchen.dto.response.ReviewLikeResponse;
import com.godavariskitchen.dto.response.ReviewReportResponse;

import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.ReviewStatus;
import com.godavariskitchen.enums.ReviewReportStatus;
import com.godavariskitchen.enums.Role;

import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.ReviewService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
@Validated
public class ReviewController {

    private final ReviewService reviewService;

    // ==========================================
    // 1. RESTAURANT RATINGS
    // ==========================================

    @PostMapping("/restaurant")
    public ResponseEntity<RestaurantReviewResponse>
            submitRestaurantReview(
                    Authentication authentication,
                    @Valid @RequestBody RestaurantReviewRequest request) {

        Long customerId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        RestaurantReviewResponse response =
                reviewService.submitRestaurantReview(
                        customerId, request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/restaurant/{reviewId}")
    public ResponseEntity<RestaurantReviewResponse>
            updateRestaurantReview(
                    @PathVariable Long reviewId,
                    Authentication authentication,
                    @Valid @RequestBody RestaurantReviewRequest request) {

        Long customerId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        return ResponseEntity.ok(
                reviewService.updateRestaurantReview(
                        reviewId, customerId, request));
    }

    @GetMapping("/restaurant")
    public ResponseEntity<Page<RestaurantReviewResponse>>
            getRestaurantReviews(
                    @PageableDefault(size = 10) Pageable pageable) {

        return ResponseEntity.ok(
                reviewService.getRestaurantReviews(
                        ReviewStatus.APPROVED, pageable));
    }

    @GetMapping("/restaurant/my-reviews")
    public ResponseEntity<Page<RestaurantReviewResponse>>
            getMyReviewHistory(
                    Authentication authentication,
                    @PageableDefault(size = 10) Pageable pageable) {

        Long customerId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        return ResponseEntity.ok(
                reviewService.getCustomerReviewHistory(
                        customerId, pageable));
    }

    @GetMapping("/restaurant/recent")
    public ResponseEntity<Page<RestaurantReviewResponse>>
            getRecentReviews(
                    @PageableDefault(size = 10) Pageable pageable) {

        return ResponseEntity.ok(
                reviewService.getRecentReviews(pageable));
    }

    @GetMapping("/restaurant/average")
    public ResponseEntity<Double> getAverageRestaurantRating() {

        return ResponseEntity.ok(
                reviewService.getAverageRestaurantRating());
    }

    @GetMapping("/restaurant/count")
    public ResponseEntity<Long> getTotalRestaurantReviews() {

        return ResponseEntity.ok(
                reviewService.getTotalRestaurantReviews());
    }

    // ==========================================
    // 2. FOOD REVIEW IMAGE UPLOAD
    // ==========================================

    @PostMapping(
            value = "/menu/{reviewId}/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<ReviewImageResponse>>
            uploadMenuReviewImages(
                    @PathVariable Long reviewId,
                    Authentication authentication,
                    @RequestParam("images") List<MultipartFile> images) {

        Long customerId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.uploadMenuReviewImages(
                        reviewId, customerId, images));
    }

    // ==========================================
    // 3. RESTAURANT REVIEW IMAGE UPLOAD
    // ==========================================

    @PostMapping(
            value = "/restaurant/{reviewId}/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<ReviewImageResponse>>
            uploadRestaurantReviewImages(
                    @PathVariable Long reviewId,
                    Authentication authentication,
                    @RequestParam("images") List<MultipartFile> images) {

        Long customerId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.uploadRestaurantReviewImages(
                        reviewId, customerId, images));
    }

    // ==========================================
    // 4. DELETE REVIEW IMAGE
    // ==========================================

    @DeleteMapping("/images/{imageId}")
    public ResponseEntity<Void> deleteReviewImage(
            @PathVariable Long imageId,
            Authentication authentication) {

        Long customerId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        reviewService.deleteReviewImage(imageId, customerId);

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // 5. MANAGER REPLY TO FOOD REVIEW
    // ==========================================

    @PostMapping("/menu/{reviewId}/reply")
    public ResponseEntity<ReviewReplyResponse> addMenuReviewReply(
            @PathVariable Long reviewId,
            Authentication authentication,
            @Valid @RequestBody ReviewReplyRequest request) {

        Long managerId =
                getAuthenticatedUserId(authentication, Role.MANAGER);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.addMenuReviewReply(
                        reviewId, managerId, request));
    }

    // ==========================================
    // 6. MANAGER REPLY TO RESTAURANT REVIEW
    // ==========================================

    @PostMapping("/restaurant/{reviewId}/reply")
    public ResponseEntity<ReviewReplyResponse>
            addRestaurantReviewReply(
                    @PathVariable Long reviewId,
                    Authentication authentication,
                    @Valid @RequestBody ReviewReplyRequest request) {

        Long managerId =
                getAuthenticatedUserId(authentication, Role.MANAGER);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.addRestaurantReviewReply(
                        reviewId, managerId, request));
    }

    // ==========================================
    // 7. UPDATE MANAGER REPLY
    // ==========================================

    @PutMapping("/replies/{replyId}")
    public ResponseEntity<ReviewReplyResponse> updateManagerReply(
            @PathVariable Long replyId,
            Authentication authentication,
            @Valid @RequestBody ReviewReplyRequest request) {

        Long managerId =
                getAuthenticatedUserId(authentication, Role.MANAGER);

        return ResponseEntity.ok(
                reviewService.updateManagerReply(
                        replyId, managerId, request));
    }

    // ==========================================
    // 8. LIKE FOOD REVIEW
    // ==========================================

    @PostMapping("/menu/{reviewId}/likes")
    public ResponseEntity<ReviewLikeResponse> likeMenuReview(
            @PathVariable Long reviewId,
            Authentication authentication) {

        Long customerId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        return ResponseEntity.ok(
                reviewService.likeMenuReview(reviewId, customerId));
    }

    @DeleteMapping("/menu/{reviewId}/likes")
    public ResponseEntity<ReviewLikeResponse> unlikeMenuReview(
            @PathVariable Long reviewId,
            Authentication authentication) {

        Long customerId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        return ResponseEntity.ok(
                reviewService.unlikeMenuReview(reviewId, customerId));
    }

    // ==========================================
    // 9. LIKE RESTAURANT REVIEW
    // ==========================================

    @PostMapping("/restaurant/{reviewId}/likes")
    public ResponseEntity<ReviewLikeResponse> likeRestaurantReview(
            @PathVariable Long reviewId,
            Authentication authentication) {

        Long customerId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        return ResponseEntity.ok(
                reviewService.likeRestaurantReview(
                        reviewId, customerId));
    }

    @DeleteMapping("/restaurant/{reviewId}/likes")
    public ResponseEntity<ReviewLikeResponse> unlikeRestaurantReview(
            @PathVariable Long reviewId,
            Authentication authentication) {

        Long customerId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        return ResponseEntity.ok(
                reviewService.unlikeRestaurantReview(
                        reviewId, customerId));
    }

    // ==========================================
    // 10. REPORT FOOD REVIEW
    // ==========================================

    @PostMapping("/menu/{reviewId}/reports")
    public ResponseEntity<ReviewReportResponse> reportMenuReview(
            @PathVariable Long reviewId,
            Authentication authentication,
            @Valid @RequestBody ReviewReportRequest request) {

        Long reporterId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.reportMenuReview(
                        reviewId, reporterId, request));
    }

    // ==========================================
    // 11. REPORT RESTAURANT REVIEW
    // ==========================================

    @PostMapping("/restaurant/{reviewId}/reports")
    public ResponseEntity<ReviewReportResponse>
            reportRestaurantReview(
                    @PathVariable Long reviewId,
                    Authentication authentication,
                    @Valid @RequestBody ReviewReportRequest request) {

        Long reporterId =
                getAuthenticatedUserId(authentication, Role.CUSTOMER);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.reportRestaurantReview(
                        reviewId, reporterId, request));
    }

    // ==========================================
    // 12. MANAGER REPORT MODERATION
    // ==========================================

    @PatchMapping("/reports/{reportId}/status")
    public ResponseEntity<ReviewReportResponse> updateReportStatus(
            @PathVariable Long reportId,
            Authentication authentication,
            @RequestParam ReviewReportStatus status) {

        Long managerId =
                getAuthenticatedUserId(authentication, Role.MANAGER);

        return ResponseEntity.ok(
                reviewService.updateReportStatus(
                        reportId, managerId, status));
    }

    // ==========================================
    // 13. MANAGER RESTAURANT REVIEW MODERATION
    // ==========================================

    @PatchMapping("/restaurant/{reviewId}/status")
    public ResponseEntity<RestaurantReviewResponse> updateReviewStatus(
            @PathVariable Long reviewId,
            Authentication authentication,
            @RequestParam ReviewStatus status) {

        getAuthenticatedUserId(authentication, Role.MANAGER);

        return ResponseEntity.ok(
                reviewService.updateReviewStatus(reviewId, status));
    }

    // ==========================================
    // AUTHENTICATION AND ROLE VALIDATION
    // ==========================================

    private Long getAuthenticatedUserId(
            Authentication authentication,
            Role requiredRole) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentication required");
        }

        Object principal = authentication.getPrincipal();

        if (!(principal instanceof CustomUserDetails userDetails)) {

            throw new AccessDeniedException(
                    "Invalid authenticated user");
        }

        User user = userDetails.getUser();

        if (user == null || user.getRole() != requiredRole) {

            throw new AccessDeniedException(
                    "You are not authorized to perform this operation");
        }

        return user.getId();
    }
}
