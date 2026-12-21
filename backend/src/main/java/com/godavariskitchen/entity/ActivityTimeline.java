package com.godavariskitchen.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "activity_timeline")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityTimeline {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // CUSTOMER
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // ==========================================
    // ACTIVITY TYPE
    // ==========================================

    @Column(nullable = false, length = 100)
    private String activityType;

    // ==========================================
    // ACTIVITY DESCRIPTION
    // ==========================================

    @Column(nullable = false, length = 500)
    private String description;

    // ==========================================
    // ACTIVITY TIMESTAMP
    // ==========================================

    @Column(nullable = false)
    private LocalDateTime createdAt;
}