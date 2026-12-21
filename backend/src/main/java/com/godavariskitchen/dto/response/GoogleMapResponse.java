
package com.godavariskitchen.dto.response;

import com.godavariskitchen.entity.GoogleMap;
import java.time.LocalDateTime;

public class GoogleMapResponse {

    private Long id;
    private String locationName;
    private String address;
    private String googleMapsUrl;
    private Double latitude;
    private Double longitude;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public GoogleMapResponse() {
    }

    public static GoogleMapResponse fromEntity(GoogleMap entity) {
        GoogleMapResponse response = new GoogleMapResponse();

        response.setId(entity.getId());
        response.setLocationName(entity.getLocationName());
        response.setAddress(entity.getAddress());
        response.setGoogleMapsUrl(entity.getGoogleMapsUrl());
        response.setLatitude(entity.getLatitude());
        response.setLongitude(entity.getLongitude());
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

    public String getLocationName() {
        return locationName;
    }

    public void setLocationName(String locationName) {
        this.locationName = locationName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getGoogleMapsUrl() {
        return googleMapsUrl;
    }

    public void setGoogleMapsUrl(String googleMapsUrl) {
        this.googleMapsUrl = googleMapsUrl;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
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
