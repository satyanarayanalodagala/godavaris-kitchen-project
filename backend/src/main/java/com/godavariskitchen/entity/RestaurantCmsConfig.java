package com.godavariskitchen.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "restaurant_cms_config")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RestaurantCmsConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // #288: Restaurant Information
    @Column(nullable = false, length = 150)
    private String restaurantName;

    @Column(length = 250)
    private String tagline;

    @Column(length = 100)
    private String cuisineType;

    @Column(length = 100)
    private String fssaiNumber;

    @Column(length = 50)
    private String gstNumber;

    @Column(length = 100)
    private String currencyCode;

    // #277: About Restaurant
    @Column(columnDefinition = "TEXT")
    private String aboutTitle;

    @Column(columnDefinition = "TEXT")
    private String aboutStory;

    @Column(columnDefinition = "TEXT")
    private String missionStatement;

    @Column(length = 500)
    private String aboutImageUrl;

    private Integer establishedYear;

    // #281: Contact Information
    @Column(length = 30)
    private String primaryPhone;

    @Column(length = 30)
    private String secondaryPhone;

    @Column(length = 150)
    private String contactEmail;

    @Column(length = 150)
    private String supportEmail;

    @Column(length = 500)
    private String addressLine1;

    @Column(length = 250)
    private String addressLine2;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(length = 20)
    private String pincode;

    @Column(length = 500)
    private String googleMapsUrl;

    private Double latitude;

    private Double longitude;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    protected void touchUpdatedAt() {
        this.updatedAt = Instant.now();
    }
}