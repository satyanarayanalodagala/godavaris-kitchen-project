
package com.godavariskitchen.dto.response;

import com.godavariskitchen.entity.CustomerTestimonial;

import java.time.LocalDateTime;

public class CustomerTestimonialResponse {

    private Long id;
    private String customerName;
    private String testimonial;
    private Integer rating;
    private String imageUrl;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public CustomerTestimonialResponse() {
    }

    public static CustomerTestimonialResponse fromEntity(
            CustomerTestimonial entity) {

        CustomerTestimonialResponse response =
                new CustomerTestimonialResponse();

        response.setId(entity.getId());
        response.setCustomerName(entity.getCustomerName());
        response.setTestimonial(entity.getTestimonial());
        response.setRating(entity.getRating());
        response.setImageUrl(entity.getImageUrl());
        response.setActive(entity.getActive());
        response.setCreatedAt(entity.getCreatedAt());
        response.setUpdatedAt(entity.getUpdatedAt());

        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getTestimonial() {
        return testimonial;
    }

    public void setTestimonial(String testimonial) {
        this.testimonial = testimonial;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
