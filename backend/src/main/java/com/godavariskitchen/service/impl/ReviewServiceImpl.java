
package com.godavariskitchen.service.impl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.godavariskitchen.dto.request.RestaurantReviewRequest;
import com.godavariskitchen.dto.request.ReviewReplyRequest;
import com.godavariskitchen.dto.request.ReviewReportRequest;

import com.godavariskitchen.dto.response.RestaurantReviewResponse;
import com.godavariskitchen.dto.response.ReviewImageResponse;
import com.godavariskitchen.dto.response.ReviewReplyResponse;
import com.godavariskitchen.dto.response.ReviewLikeResponse;
import com.godavariskitchen.dto.response.ReviewReportResponse;

import com.godavariskitchen.entity.MenuReview;
import com.godavariskitchen.entity.RestaurantReview;
import com.godavariskitchen.entity.ReviewImage;
import com.godavariskitchen.entity.ReviewReply;
import com.godavariskitchen.entity.ReviewLike;
import com.godavariskitchen.entity.ReviewReport;
import com.godavariskitchen.entity.User;

import com.godavariskitchen.enums.Role;
import com.godavariskitchen.enums.ReviewStatus;
import com.godavariskitchen.enums.ReviewReportStatus;

import com.godavariskitchen.repository.MenuReviewRepository;
import com.godavariskitchen.repository.RestaurantReviewRepository;
import com.godavariskitchen.repository.ReviewImageRepository;
import com.godavariskitchen.repository.ReviewReplyRepository;
import com.godavariskitchen.repository.ReviewLikeRepository;
import com.godavariskitchen.repository.ReviewReportRepository;
import com.godavariskitchen.repository.UserRepository;

import com.godavariskitchen.service.ReviewService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewServiceImpl implements ReviewService {

    private final RestaurantReviewRepository reviewRepository;
    private final MenuReviewRepository menuReviewRepository;
    private final ReviewImageRepository reviewImageRepository;
    private final ReviewReplyRepository reviewReplyRepository;
    private final ReviewLikeRepository reviewLikeRepository;
    private final ReviewReportRepository reviewReportRepository;
    private final UserRepository userRepository;

    private static final int MAX_IMAGES_PER_REVIEW = 5;
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;

    private static final Path IMAGE_ROOT =
            Path.of("uploads", "review-images");

    private static final String IMAGE_URL_PREFIX =
            "/uploads/review-images/";

    // ==========================================
    // 1. RESTAURANT RATINGS
    // ==========================================

    @Override
    public RestaurantReviewResponse submitRestaurantReview(
            Long customerId,
            RestaurantReviewRequest request) {

        User customer = getCustomer(customerId);
        requireCustomer(customer);

        if (request == null || request.getRating() == null
                || request.getRating() < 1 || request.getRating() > 5) {
            throw new IllegalArgumentException(
                    "Rating must be between 1 and 5");
        }

        if (reviewRepository.existsByCustomerId(customerId)) {
            throw new IllegalStateException(
                    "You have already submitted a restaurant review");
        }

        RestaurantReview review = new RestaurantReview();
        review.setCustomerId(customerId);
        review.setRating(request.getRating());
        review.setComments(normalizeComments(request.getComments()));
        review.setStatus(ReviewStatus.PENDING);

        RestaurantReview saved = reviewRepository.save(review);

        return mapToResponse(saved, customer);
    }

    @Override
    public RestaurantReviewResponse updateRestaurantReview(
            Long reviewId,
            Long customerId,
            RestaurantReviewRequest request) {

        User customer = getCustomer(customerId);
        requireCustomer(customer);

        RestaurantReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Restaurant review not found"));

        if (!review.getCustomerId().equals(customerId)) {
            throw new SecurityException(
                    "You are not authorized to update this review");
        }

        if (request == null || request.getRating() == null
                || request.getRating() < 1 || request.getRating() > 5) {
            throw new IllegalArgumentException(
                    "Rating must be between 1 and 5");
        }

        review.setRating(request.getRating());
        review.setComments(normalizeComments(request.getComments()));
        review.setStatus(ReviewStatus.PENDING);

        RestaurantReview updated = reviewRepository.save(review);

        return mapToResponse(updated, customer);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RestaurantReviewResponse> getRestaurantReviews(
            ReviewStatus status,
            Pageable pageable) {

        Page<RestaurantReview> reviews;

        if (status == null) {
            reviews = reviewRepository.findAll(pageable);
        } else {
            reviews = reviewRepository.findByStatus(status, pageable);
        }

        return reviews.map(review ->
                mapToResponse(
                        review,
                        getCustomer(review.getCustomerId())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RestaurantReviewResponse> getCustomerReviewHistory(
            Long customerId,
            Pageable pageable) {

        Page<RestaurantReview> reviews =
                reviewRepository.findByCustomerId(customerId, pageable);

        return reviews.map(review ->
                mapToResponse(review, getCustomer(review.getCustomerId())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RestaurantReviewResponse> getRecentReviews(
            Pageable pageable) {

        Page<RestaurantReview> reviews =
                reviewRepository.findByStatusOrderByCreatedAtDesc(
                        ReviewStatus.APPROVED,
                        pageable);

        return reviews.map(review ->
                mapToResponse(
                        review,
                        getCustomer(review.getCustomerId())));
    }

    @Override
    public RestaurantReviewResponse updateReviewStatus(
            Long reviewId,
            ReviewStatus status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Review status is required");
        }

        RestaurantReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Restaurant review not found"));

        review.setStatus(status);

        RestaurantReview updated = reviewRepository.save(review);

        return mapToResponse(
                updated,
                getCustomer(updated.getCustomerId()));
    }

    @Override
    @Transactional(readOnly = true)
    public Double getAverageRestaurantRating() {

        Double average =
                reviewRepository.findAverageRatingByStatus(
                        ReviewStatus.APPROVED);

        return average != null ? average : 0.0;
    }

    @Override
    @Transactional(readOnly = true)
    public long getTotalRestaurantReviews() {
        return reviewRepository.count();
    }

    @Override
    @Transactional(readOnly = true)
    public long getReviewCountByStatus(ReviewStatus status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Review status is required");
        }

        return reviewRepository.countByStatus(status);
    }

    // ==========================================
    // 2. FOOD REVIEW IMAGE UPLOAD
    // ==========================================

    @Override
    public List<ReviewImageResponse> uploadMenuReviewImages(
            Long menuReviewId,
            Long customerId,
            List<MultipartFile> images) {

        User customer = getCustomer(customerId);
        requireCustomer(customer);

        MenuReview review = menuReviewRepository.findById(menuReviewId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Food review not found"));

        if (!review.getCustomer().getId().equals(customerId)) {
            throw new SecurityException(
                    "You cannot upload images to another customer's review");
        }

        long existingCount =
                reviewImageRepository.countByMenuReviewId(menuReviewId);

        return saveReviewImages(
                review,
                null,
                menuReviewId,
                customerId,
                images,
                existingCount,
                "menu");
    }

    // ==========================================
    // 3. RESTAURANT REVIEW IMAGE UPLOAD
    // ==========================================

    @Override
    public List<ReviewImageResponse> uploadRestaurantReviewImages(
            Long restaurantReviewId,
            Long customerId,
            List<MultipartFile> images) {

        User customer = getCustomer(customerId);
        requireCustomer(customer);

        RestaurantReview review =
                reviewRepository.findById(restaurantReviewId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Restaurant review not found"));

        if (!review.getCustomerId().equals(customerId)) {
            throw new SecurityException(
                    "You cannot upload images to another customer's review");
        }

        long existingCount =
                reviewImageRepository.countByRestaurantReviewId(
                        restaurantReviewId);

        return saveReviewImages(
                null,
                review,
                restaurantReviewId,
                customerId,
                images,
                existingCount,
                "restaurant");
    }

    private List<ReviewImageResponse> saveReviewImages(
            MenuReview menuReview,
            RestaurantReview restaurantReview,
            Long reviewId,
            Long customerId,
            List<MultipartFile> images,
            long existingCount,
            String folder) {

        if (images == null || images.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select at least one image");
        }

        if (existingCount + images.size() > MAX_IMAGES_PER_REVIEW) {
            throw new IllegalArgumentException(
                    "Maximum 5 images are allowed per review");
        }

        List<Path> createdFiles = new ArrayList<>();
        List<ReviewImageResponse> responses = new ArrayList<>();

        try {
            Path directory = IMAGE_ROOT.resolve(folder)
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(directory);

            for (MultipartFile file : images) {

                validateImage(file);

                String extension = getExtension(
                        file.getOriginalFilename());

                String fileName = UUID.randomUUID()
                        + extension;

                Path destination = directory.resolve(fileName)
                        .normalize();

                if (!destination.startsWith(directory)) {
                    throw new SecurityException(
                            "Invalid image file path");
                }

                Files.copy(
                        file.getInputStream(),
                        destination,
                        StandardCopyOption.REPLACE_EXISTING);

                createdFiles.add(destination);

                String imageUrl =
                        IMAGE_URL_PREFIX + folder + "/" + fileName;

                ReviewImage reviewImage = new ReviewImage();
                reviewImage.setMenuReview(menuReview);
                reviewImage.setRestaurantReview(restaurantReview);
                reviewImage.setImageUrl(imageUrl);

                ReviewImage saved =
                        reviewImageRepository.save(reviewImage);

                responses.add(
                        ReviewImageResponse.builder()
                                .id(saved.getId())
                                .reviewId(reviewId)
                                .imageUrl(saved.getImageUrl())
                                .createdAt(saved.getCreatedAt())
                                .build());
            }

            return responses;

        } catch (IOException | RuntimeException exception) {

            for (Path path : createdFiles) {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }

            throw new IllegalStateException(
                    "Unable to upload review images: "
                            + exception.getMessage(),
                    exception);
        }
    }

    private void validateImage(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Image file cannot be empty");
        }

        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException(
                    "Each image must be 5 MB or smaller");
        }

        String extension = getExtension(file.getOriginalFilename());

        if (!extension.equals(".jpg")
                && !extension.equals(".jpeg")
                && !extension.equals(".png")
                && !extension.equals(".webp")) {

            throw new IllegalArgumentException(
                    "Only JPG, JPEG, PNG and WebP images are allowed");
        }

        String contentType = file.getContentType();

        if (contentType == null
                || !(contentType.equalsIgnoreCase("image/jpeg")
                || contentType.equalsIgnoreCase("image/jpg")
                || contentType.equalsIgnoreCase("image/png")
                || contentType.equalsIgnoreCase("image/webp")
                || contentType.equalsIgnoreCase(
                        "application/octet-stream"))) {

            throw new IllegalArgumentException(
                    "Invalid image content type");
        }
    }

    private String getExtension(String originalFilename) {

        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException(
                    "Image filename is missing");
        }

        String filename = originalFilename.replace("\\", "/");
        filename = filename.substring(filename.lastIndexOf('/') + 1);

        int dotIndex = filename.lastIndexOf('.');

        if (dotIndex < 0) {
            throw new IllegalArgumentException(
                    "Image file extension is missing");
        }

        return filename.substring(dotIndex).toLowerCase(Locale.ROOT);
    }

    // ==========================================
    // 4. DELETE REVIEW IMAGE
    // ==========================================

    @Override
    public void deleteReviewImage(Long imageId, Long customerId) {

        User customer = getCustomer(customerId);
        requireCustomer(customer);

        ReviewImage image = reviewImageRepository.findById(imageId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Review image not found"));

        boolean belongsToCustomer = false;

        if (image.getMenuReview() != null
                && image.getRestaurantReview() == null) {

            belongsToCustomer = image.getMenuReview()
                    .getCustomer()
                    .getId()
                    .equals(customerId);

        } else if (image.getRestaurantReview() != null
                && image.getMenuReview() == null) {

            belongsToCustomer = image.getRestaurantReview()
                    .getCustomerId()
                    .equals(customerId);
        }

        if (!belongsToCustomer) {
            throw new SecurityException(
                    "You are not authorized to delete this image");
        }

        String imageUrl = image.getImageUrl();

        reviewImageRepository.delete(image);

        deleteStoredImage(imageUrl);
    }

    private void deleteStoredImage(String imageUrl) {

        if (imageUrl == null
                || !imageUrl.startsWith(IMAGE_URL_PREFIX)) {
            return;
        }

        try {
            String relativePath =
                    imageUrl.substring(IMAGE_URL_PREFIX.length());

            Path root = IMAGE_ROOT.toAbsolutePath().normalize();
            Path file = root.resolve(relativePath).normalize();

            if (file.startsWith(root)) {
                Files.deleteIfExists(file);
            }

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to delete stored review image",
                    exception);
        }
    }

    // ==========================================
    // 5. MANAGER REPLIES
    // ==========================================

    @Override
    public ReviewReplyResponse addMenuReviewReply(
            Long menuReviewId,
            Long managerId,
            ReviewReplyRequest request) {

        User manager = getManager(managerId);
        validateReplyRequest(request);

        MenuReview review = menuReviewRepository.findById(menuReviewId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Food review not found"));

        if (reviewReplyRepository.existsByMenuReviewId(menuReviewId)) {
            throw new IllegalStateException(
                    "A reply already exists for this food review");
        }

        ReviewReply reply = new ReviewReply();
        reply.setMenuReview(review);
        reply.setRestaurantReview(null);
        reply.setManagerId(manager.getId());
        reply.setReply(request.getReply().trim());

        return mapReplyToResponse(
                reviewReplyRepository.save(reply));
    }

    @Override
    public ReviewReplyResponse addRestaurantReviewReply(
            Long restaurantReviewId,
            Long managerId,
            ReviewReplyRequest request) {

        User manager = getManager(managerId);
        validateReplyRequest(request);

        RestaurantReview review =
                reviewRepository.findById(restaurantReviewId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Restaurant review not found"));

        if (reviewReplyRepository.existsByRestaurantReviewId(
                restaurantReviewId)) {
            throw new IllegalStateException(
                    "A reply already exists for this restaurant review");
        }

        ReviewReply reply = new ReviewReply();
        reply.setMenuReview(null);
        reply.setRestaurantReview(review);
        reply.setManagerId(manager.getId());
        reply.setReply(request.getReply().trim());

        return mapReplyToResponse(
                reviewReplyRepository.save(reply));
    }

    @Override
    public ReviewReplyResponse updateManagerReply(
            Long replyId,
            Long managerId,
            ReviewReplyRequest request) {

        User manager = getManager(managerId);
        validateReplyRequest(request);

        ReviewReply reply = reviewReplyRepository.findById(replyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Manager reply not found"));

        if (!reply.getManagerId().equals(manager.getId())) {
            throw new SecurityException(
                    "You cannot update another manager's reply");
        }

        boolean exactlyOneReview =
                (reply.getMenuReview() != null)
                != (reply.getRestaurantReview() != null);

        if (!exactlyOneReview) {
            throw new IllegalStateException(
                    "Reply must belong to exactly one review");
        }

        reply.setReply(request.getReply().trim());

        return mapReplyToResponse(
                reviewReplyRepository.save(reply));
    }

    private void validateReplyRequest(ReviewReplyRequest request) {

        if (request == null || request.getReply() == null
                || request.getReply().isBlank()) {
            throw new IllegalArgumentException(
                    "Reply cannot be empty");
        }

        if (request.getReply().trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "Reply cannot exceed 1000 characters");
        }
    }

    private ReviewReplyResponse mapReplyToResponse(
            ReviewReply reply) {

        return ReviewReplyResponse.builder()
                .id(reply.getId())
                .menuReviewId(
                        reply.getMenuReview() == null
                                ? null
                                : reply.getMenuReview().getId())
                .restaurantReviewId(
                        reply.getRestaurantReview() == null
                                ? null
                                : reply.getRestaurantReview().getId())
                .reply(reply.getReply())
                .managerId(reply.getManagerId())
                .createdAt(reply.getCreatedAt())
                .updatedAt(reply.getUpdatedAt())
                .build();
    }

    // ==========================================
    // 6. FOOD REVIEW LIKES
    // ==========================================

    @Override
    public ReviewLikeResponse likeMenuReview(
            Long menuReviewId,
            Long customerId) {

        User customer = getCustomer(customerId);
        requireCustomer(customer);

        MenuReview review = menuReviewRepository.findById(menuReviewId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Food review not found"));

        if (!reviewLikeRepository.existsByMenuReviewIdAndCustomerId(
                menuReviewId, customerId)) {

            ReviewLike like = new ReviewLike();
            like.setMenuReview(review);
            like.setRestaurantReview(null);
            like.setCustomerId(customerId);

            reviewLikeRepository.save(like);
        }

        return mapMenuLikeResponse(menuReviewId, customerId);
    }

    @Override
    public ReviewLikeResponse unlikeMenuReview(
            Long menuReviewId,
            Long customerId) {

        User customer = getCustomer(customerId);
        requireCustomer(customer);

        if (!menuReviewRepository.existsById(menuReviewId)) {
            throw new IllegalArgumentException(
                    "Food review not found");
        }

        reviewLikeRepository.deleteByMenuReviewIdAndCustomerId(
                menuReviewId, customerId);

        return mapMenuLikeResponse(menuReviewId, customerId);
    }

    private ReviewLikeResponse mapMenuLikeResponse(
            Long reviewId,
            Long customerId) {

        return ReviewLikeResponse.builder()
                .reviewId(reviewId)
                .totalLikes(reviewLikeRepository.countByMenuReviewId(reviewId))
                .likedByCurrentCustomer(
                        reviewLikeRepository
                                .existsByMenuReviewIdAndCustomerId(
                                        reviewId, customerId))
                .build();
    }

    // ==========================================
    // 7. RESTAURANT REVIEW LIKES
    // ==========================================

    @Override
    public ReviewLikeResponse likeRestaurantReview(
            Long restaurantReviewId,
            Long customerId) {

        User customer = getCustomer(customerId);
        requireCustomer(customer);

        RestaurantReview review =
                reviewRepository.findById(restaurantReviewId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Restaurant review not found"));

        if (!reviewLikeRepository
                .existsByRestaurantReviewIdAndCustomerId(
                        restaurantReviewId, customerId)) {

            ReviewLike like = new ReviewLike();
            like.setMenuReview(null);
            like.setRestaurantReview(review);
            like.setCustomerId(customerId);

            reviewLikeRepository.save(like);
        }

        return mapRestaurantLikeResponse(
                restaurantReviewId, customerId);
    }

    @Override
    public ReviewLikeResponse unlikeRestaurantReview(
            Long restaurantReviewId,
            Long customerId) {

        User customer = getCustomer(customerId);
        requireCustomer(customer);

        if (!reviewRepository.existsById(restaurantReviewId)) {
            throw new IllegalArgumentException(
                    "Restaurant review not found");
        }

        reviewLikeRepository.deleteByRestaurantReviewIdAndCustomerId(
                restaurantReviewId, customerId);

        return mapRestaurantLikeResponse(
                restaurantReviewId, customerId);
    }

    private ReviewLikeResponse mapRestaurantLikeResponse(
            Long reviewId,
            Long customerId) {

        return ReviewLikeResponse.builder()
                .reviewId(reviewId)
                .totalLikes(
                        reviewLikeRepository.countByRestaurantReviewId(
                                reviewId))
                .likedByCurrentCustomer(
                        reviewLikeRepository
                                .existsByRestaurantReviewIdAndCustomerId(
                                        reviewId, customerId))
                .build();
    }

    // ==========================================
    // 8. FOOD REVIEW REPORTS
    // ==========================================

    @Override
    public ReviewReportResponse reportMenuReview(
            Long menuReviewId,
            Long reporterId,
            ReviewReportRequest request) {

        User reporter = getCustomer(reporterId);
        requireCustomer(reporter);
        validateReportRequest(request);

        MenuReview review = menuReviewRepository.findById(menuReviewId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Food review not found"));

        if (review.getCustomer().getId().equals(reporterId)) {
            throw new IllegalArgumentException(
                    "You cannot report your own review");
        }

        if (reviewReportRepository
                .existsByMenuReviewIdAndReporterId(
                        menuReviewId, reporterId)) {
            throw new IllegalStateException(
                    "You have already reported this review");
        }

        ReviewReport report = new ReviewReport();
        report.setMenuReview(review);
        report.setRestaurantReview(null);
        report.setReporterId(reporterId);
        report.setReason(request.getReason());
        report.setDescription(normalizeDescription(
                request.getDescription()));
        report.setStatus(ReviewReportStatus.PENDING);

        return mapReportToResponse(
                reviewReportRepository.save(report));
    }

    // ==========================================
    // 9. RESTAURANT REVIEW REPORTS
    // ==========================================

    @Override
    public ReviewReportResponse reportRestaurantReview(
            Long restaurantReviewId,
            Long reporterId,
            ReviewReportRequest request) {

        User reporter = getCustomer(reporterId);
        requireCustomer(reporter);
        validateReportRequest(request);

        RestaurantReview review =
                reviewRepository.findById(restaurantReviewId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Restaurant review not found"));

        if (review.getCustomerId().equals(reporterId)) {
            throw new IllegalArgumentException(
                    "You cannot report your own review");
        }

        if (reviewReportRepository
                .existsByRestaurantReviewIdAndReporterId(
                        restaurantReviewId, reporterId)) {
            throw new IllegalStateException(
                    "You have already reported this review");
        }

        ReviewReport report = new ReviewReport();
        report.setMenuReview(null);
        report.setRestaurantReview(review);
        report.setReporterId(reporterId);
        report.setReason(request.getReason());
        report.setDescription(normalizeDescription(
                request.getDescription()));
        report.setStatus(ReviewReportStatus.PENDING);

        return mapReportToResponse(
                reviewReportRepository.save(report));
    }

    // ==========================================
    // 10. REPORT MODERATION
    // ==========================================

    @Override
    public ReviewReportResponse updateReportStatus(
            Long reportId,
            Long managerId,
            ReviewReportStatus status) {

        User manager = getManager(managerId);

        if (status == null) {
            throw new IllegalArgumentException(
                    "Report status is required");
        }

        ReviewReport report = reviewReportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Review report not found"));

        boolean exactlyOneReview =
                (report.getMenuReview() != null)
                != (report.getRestaurantReview() != null);

        if (!exactlyOneReview) {
            throw new IllegalStateException(
                    "Report must belong to exactly one review");
        }

        report.setStatus(status);
        report.setReviewedBy(manager.getId());
        report.setReviewedAt(LocalDateTime.now());

        return mapReportToResponse(
                reviewReportRepository.save(report));
    }

    private void validateReportRequest(ReviewReportRequest request) {

        if (request == null || request.getReason() == null) {
            throw new IllegalArgumentException(
                    "Report reason is required");
        }

        if (request.getDescription() != null
                && request.getDescription().trim().length() > 500) {
            throw new IllegalArgumentException(
                    "Report description cannot exceed 500 characters");
        }
    }

    private String normalizeDescription(String description) {

        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }

    private ReviewReportResponse mapReportToResponse(
            ReviewReport report) {

        return ReviewReportResponse.builder()
                .id(report.getId())
                .menuReviewId(
                        report.getMenuReview() == null
                                ? null
                                : report.getMenuReview().getId())
                .restaurantReviewId(
                        report.getRestaurantReview() == null
                                ? null
                                : report.getRestaurantReview().getId())
                .reporterId(report.getReporterId())
                .reason(report.getReason())
                .description(report.getDescription())
                .status(report.getStatus())
                .reviewedBy(report.getReviewedBy())
                .reviewedAt(report.getReviewedAt())
                .createdAt(report.getCreatedAt())
                .build();
    }

    // ==========================================
    // 11. COMMON VALIDATION AND MAPPING
    // ==========================================

    private User getCustomer(Long customerId) {

        return userRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found"));
    }

    private void requireCustomer(User user) {

        if (user.getRole() != Role.CUSTOMER) {
            throw new SecurityException(
                    "Only customers can perform this operation");
        }
    }

    private User getManager(Long managerId) {

        User manager = userRepository.findById(managerId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Manager not found"));

        if (manager.getRole() != Role.MANAGER) {
            throw new SecurityException(
                    "Only managers can perform this operation");
        }

        return manager;
    }

    private String normalizeComments(String comments) {

        if (comments == null || comments.isBlank()) {
            return null;
        }

        return comments.trim();
    }

    private RestaurantReviewResponse mapToResponse(
            RestaurantReview review,
            User customer) {

        String firstName = customer.getFirstName() == null
                ? ""
                : customer.getFirstName().trim();

        String lastName = customer.getLastName() == null
                ? ""
                : customer.getLastName().trim();

        String customerName =
                (firstName + " " + lastName).trim();

        return RestaurantReviewResponse.builder()
                .id(review.getId())
                .customerId(review.getCustomerId())
                .customerName(customerName)
                .rating(review.getRating())
                .comments(review.getComments())
                .status(review.getStatus())
                .createdAt(review.getCreatedAt())
                .updatedAt(review.getUpdatedAt())
                .build();
    }
}
