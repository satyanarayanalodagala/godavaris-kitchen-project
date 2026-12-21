package com.godavariskitchen.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "wishlists",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_wishlist_user_menu",
                        columnNames = {"user_id", "menu_id"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_wishlist_user",
                        columnList = "user_id"
                ),
                @Index(
                        name = "idx_wishlist_menu",
                        columnList = "menu_id"
                ),
                @Index(
                        name = "idx_wishlist_active",
                        columnList = "active"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Wishlist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // CUSTOMER
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_wishlist_user"
            )
    )
    private User user;

    // ==========================================
    // MENU ITEM
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "menu_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_wishlist_menu"
            )
    )
    private Menu menu;

    // ==========================================
    // ACTIVE STATUS
    // ==========================================

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    // ==========================================
    // AUDIT TIMESTAMPS
    // ==========================================

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();
}