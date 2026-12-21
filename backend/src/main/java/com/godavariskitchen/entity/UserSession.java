package com.godavariskitchen.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_sessions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // USER
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false
    )
    private User user;

    // ==========================================
    // REFRESH TOKEN HASH
    // ==========================================

    /**
     * Stores only the hashed refresh token.
     *
     * The actual refresh token is never stored
     * directly in the database.
     */
    @Column(
            nullable = false,
            unique = true,
            length = 255
    )
    private String refreshTokenHash;

    // ==========================================
    // REMEMBER ME
    // ==========================================

    @Column(nullable = false)
    @Builder.Default
    private Boolean rememberMe = false;

    // ==========================================
    // SESSION STATUS
    // ==========================================

    @Column(nullable = false)
    @Builder.Default
    private Boolean revoked = false;

    // ==========================================
    // SESSION EXPIRATION
    // ==========================================

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    // ==========================================
    // SESSION TIMESTAMPS
    // ==========================================

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column
    private LocalDateTime lastUsedAt;

    @Column
    private LocalDateTime revokedAt;

    // ==========================================
    // CLIENT INFORMATION
    // ==========================================

    @Column(length = 45)
    private String ipAddress;

    @Column(length = 500)
    private String userAgent;

    // ==========================================
    // OPTIMISTIC LOCKING
    // ==========================================

    /**
     * Used to prevent concurrent modifications
     * to the same session record.
     *
     * Hibernate automatically increments this
     * value whenever the entity is updated.
     */
    @Version
    @Column(nullable = false)
    @Builder.Default
    private Long version = 0L;

    // ==========================================
    // SESSION VALIDITY HELPER
    // ==========================================

    public boolean isValid() {

        return !Boolean.TRUE.equals(revoked)
                && expiresAt != null
                && expiresAt.isAfter(
                        LocalDateTime.now());
    }
}