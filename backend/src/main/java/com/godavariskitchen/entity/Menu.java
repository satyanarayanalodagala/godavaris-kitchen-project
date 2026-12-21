
package com.godavariskitchen.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.godavariskitchen.enums.MenuCategory;
import com.godavariskitchen.enums.SpiceLevel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "menu_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Menu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(length = 500)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private MenuCategory category;

    // FEATURE #58: SPICE LEVEL
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private SpiceLevel spiceLevel = SpiceLevel.MEDIUM;

    // FEATURE #59: FOOD DETAILS
    @Column(columnDefinition = "TEXT")
    private String ingredients;

    @Column(columnDefinition = "TEXT")
    private String allergens;

    @Column(length = 100)
    private String servingSize;

    private Integer calories;

    // FEATURE #60: AVAILABILITY STATUS
    @Column(nullable = false)
    @Builder.Default
    private Boolean available = true;

    // FEATURE #61: OUT OF STOCK
    @Column(nullable = false)
    @Builder.Default
    private Boolean outOfStock = false;

    // FEATURE #62: ESTIMATED PREPARATION TIME
    private Integer preparationTime;

    @Column(nullable = false)
    @Builder.Default
    private Boolean vegetarian = true;

    // FEATURE #43: CHEF'S RECOMMENDATIONS
    @Column(nullable = false)
    @Builder.Default
    private Boolean signature = false;

    // FEATURE #65: FEATURED DISHES
    @Column(nullable = false)
    @Builder.Default
    private Boolean featured = false;

    @Column(nullable = false)
    @Builder.Default
    private Integer featuredPriority = 0;

    // FEATURE #66: SEASONAL MENU
    @Column(nullable = false)
    @Builder.Default
    private Boolean seasonal = false;

    private LocalDate seasonStartDate;

    private LocalDate seasonEndDate;

    // FEATURE #67: MENU SCHEDULING
    @Column(nullable = false)
    @Builder.Default
    private Boolean scheduled = false;

    private LocalDateTime scheduleStartDateTime;

    private LocalDateTime scheduleEndDateTime;

    // SOFT DELETION
    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {

        LocalDateTime now = LocalDateTime.now();

        createdAt = now;
        updatedAt = now;

        if (spiceLevel == null) spiceLevel = SpiceLevel.MEDIUM;
        if (available == null) available = true;
        if (outOfStock == null) outOfStock = false;
        if (vegetarian == null) vegetarian = true;
        if (signature == null) signature = false;
        if (featured == null) featured = false;
        if (featuredPriority == null) featuredPriority = 0;
        if (seasonal == null) seasonal = false;
        if (scheduled == null) scheduled = false;
        if (active == null) active = true;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
