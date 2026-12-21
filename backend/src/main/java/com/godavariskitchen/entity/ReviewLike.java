
package com.godavariskitchen.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
    name = "review_likes",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_menu_review_like_customer",
            columnNames = {"menu_review_id", "customer_id"}
        ),
        @UniqueConstraint(
            name = "uk_restaurant_review_like_customer",
            columnNames = {"restaurant_review_id", "customer_id"}
        )
    }
)
@Getter
@Setter
public class ReviewLike {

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

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
