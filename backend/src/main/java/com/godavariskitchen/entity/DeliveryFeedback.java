package com.godavariskitchen.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "delivery_feedbacks")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long deliveryId;

    @Column(nullable = false)
    private Long customerId;

    private Long driverId;

    @Column(nullable = false)
    private Integer overallRating;

    @Column(nullable = false)
    private Integer foodQualityRating;

    @Column(nullable = false)
    private Integer deliveryPartnerRating;

    private Integer packagingRating;

    @Column(length = 250)
    private String quickTags;

    @Column(length = 1000)
    private String comments;

    @Builder.Default
    @Column(nullable = false)
    private Boolean recommendToFriends = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime submittedAt;
}