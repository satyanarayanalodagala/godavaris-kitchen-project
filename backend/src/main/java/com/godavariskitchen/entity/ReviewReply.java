
package com.godavariskitchen.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "review_replies")
@Getter
@Setter
public class ReviewReply {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "menu_review_id",
        unique = true
    )
    private MenuReview menuReview;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "restaurant_review_id",
        unique = true
    )
    private RestaurantReview restaurantReview;

    @NotBlank
    @Size(max = 1000)
    @Column(nullable = false, length = 1000)
    private String reply;

    @Column(nullable = false)
    private Long managerId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
