package com.godavariskitchen.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notification_preferences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // CUSTOMER
    // ==========================================

    @Column(nullable = false, unique = true)
    private Long customerId;

    // ==========================================
    // EMAIL NOTIFICATIONS
    // ==========================================

    @Column(nullable = false)
    private boolean emailNotifications;

    // ==========================================
    // ORDER NOTIFICATIONS
    // ==========================================

    @Column(nullable = false)
    private boolean orderNotifications;

    // ==========================================
    // PAYMENT NOTIFICATIONS
    // ==========================================

    @Column(nullable = false)
    private boolean paymentNotifications;

    // ==========================================
    // PROMOTIONAL NOTIFICATIONS
    // ==========================================

    @Column(nullable = false)
    private boolean promotionalNotifications;

    // ==========================================
    // TIMESTAMPS
    // ==========================================

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;
}