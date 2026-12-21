
package com.godavariskitchen.entity;

import java.time.LocalDateTime;

import com.godavariskitchen.enums.ReviewReportReason;
import com.godavariskitchen.enums.ReviewReportStatus;

import jakarta.persistence.*;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
    name = "review_reports",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_menu_review_report_customer",
            columnNames = {"menu_review_id", "reporter_id"}
        ),
        @UniqueConstraint(
            name = "uk_restaurant_review_report_customer",
            columnNames = {"restaurant_review_id", "reporter_id"}
        )
    }
)
@Getter
@Setter
public class ReviewReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Food review
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "menu_review_id", nullable = true)
    private MenuReview menuReview;

    // Restaurant review
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_review_id", nullable = true)
    private RestaurantReview restaurantReview;

    @Column(name = "reporter_id", nullable = false)
    private Long reporterId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ReviewReportReason reason;

    @Size(max = 500)
    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReviewReportStatus status = ReviewReportStatus.PENDING;

    private Long reviewedBy;

    private LocalDateTime reviewedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();

        if (status == null) {
            status = ReviewReportStatus.PENDING;
        }
    }
}
