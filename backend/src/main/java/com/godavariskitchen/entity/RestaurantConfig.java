package com.godavariskitchen.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "restaurant_config")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RestaurantConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String restaurantName;

    @Column(length = 30)
    private String gstNumber;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal gstPercentage;

    @Column(length = 20)
    private String contactPhone;

    @Column(length = 120)
    private String supportEmail;

    @Column(length = 300)
    private String address;

    @Column(length = 20)
    private String openingTime;

    @Column(length = 20)
    private String closingTime;

    @Column(nullable = false)
    private Double deliveryRadiusKm;

    @Builder.Default
    @Column(nullable = false)
    private boolean acceptingOrders = true;

    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}